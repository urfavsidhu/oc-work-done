package com.ocworkdone.passport.background;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

/** Removes a portrait background and composites it over the requested solid color. */
public interface BackgroundRemover {
    BufferedImage remove(BufferedImage input, Color backgroundColor);

    default BufferedImage remove(BufferedImage input, Color backgroundColor, Consumer<BackgroundRemovalStep> progress) {
        BufferedImage result = remove(input, backgroundColor);
        progress.accept(BackgroundRemovalStep.MASK_READY);
        progress.accept(BackgroundRemovalStep.COMPOSITE_READY);
        return result;
    }
}
