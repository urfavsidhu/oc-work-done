package com.ocworkdone.passport.background;

import java.awt.*;
import java.awt.image.BufferedImage;

/** Smoothly maps the model alpha matte back to the original crop dimensions. */
final class MattePostProcessor {
    AlphaMatte restore(float[] modelValues, MattingInput input) {
        BufferedImage model = new BufferedImage(input.inferenceWidth(), input.inferenceHeight(), BufferedImage.TYPE_BYTE_GRAY);
        for (int y = 0; y < input.inferenceHeight(); y++) for (int x = 0; x < input.inferenceWidth(); x++) {
            int index = y * input.inferenceWidth() + x;
            float alpha = Float.isFinite(modelValues[index]) ? Math.max(0, Math.min(1, modelValues[index])) : 0;
            model.getRaster().setSample(x, y, 0, Math.round(alpha * 255));
        }
        BufferedImage content = model.getSubimage(input.leftPadding(), input.topPadding(), input.resizedWidth(), input.resizedHeight());
        BufferedImage restored = new BufferedImage(input.sourceWidth(), input.sourceHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = restored.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(content, 0, 0, input.sourceWidth(), input.sourceHeight(), null);
        } finally { graphics.dispose(); }
        float[] values = new float[input.sourceWidth() * input.sourceHeight()];
        for (int y = 0; y < input.sourceHeight(); y++) for (int x = 0; x < input.sourceWidth(); x++)
            values[y * input.sourceWidth() + x] = restored.getRaster().getSample(x, y, 0) / 255f;
        restored.flush(); model.flush();
        return new AlphaMatte(values, input.sourceWidth(), input.sourceHeight());
    }
}
