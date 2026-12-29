package com.ocworkdone.passport.background;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/** Produces a reusable alpha foreground; color compositing is a separate cheap operation. */
public interface BackgroundRemover {
    BufferedImage extractForeground(BufferedImage input, java.util.function.Consumer<BackgroundRemovalStep> progress);

    default BufferedImage extractForeground(BufferedImage input) {
        return extractForeground(input, ignored -> { });
    }

    default BufferedImage compositeForeground(BufferedImage foreground, Color backgroundColor) {
        if (foreground == null || backgroundColor == null) throw new IllegalArgumentException("Foreground and background color are required.");
        return new AlphaCompositor().composite(foreground, backgroundColor);
    }

    default BufferedImage remove(BufferedImage input, Color backgroundColor) {
        return remove(input, backgroundColor, ignored -> { });
    }

    default BufferedImage remove(BufferedImage input, Color backgroundColor, Consumer<BackgroundRemovalStep> progress) {
        BufferedImage foreground = extractForeground(input, progress);
        try {
            BufferedImage result = compositeForeground(foreground, backgroundColor);
            progress.accept(BackgroundRemovalStep.COMPOSITE_READY);
            return result;
        } finally {
            foreground.flush();
        }
    }
}
