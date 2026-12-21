package com.ocworkdone.passport.background;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.FloatBuffer;

/** Matches the upstream MODNet ONNX example: RGB, NCHW, float32, (channel - 127.5) / 127.5. */
final class ModNetPreprocessor {
    static final int REFERENCE_SIZE = 512;

    MattingInput prepare(BufferedImage source) {
        double scale = Math.min((double) REFERENCE_SIZE / source.getWidth(),
                (double) REFERENCE_SIZE / source.getHeight());
        int resizedWidth = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int resizedHeight = Math.max(1, (int) Math.round(source.getHeight() * scale));
        // MODNet has five stride-2 stages. Pad minimally so both inference axes are divisible by 32.
        int width = Math.max(32, (resizedWidth + 31) / 32 * 32);
        int height = Math.max(32, (resizedHeight + 31) / 32 * 32);
        int left = (width - resizedWidth) / 2;
        int top = (height - resizedHeight) / 2;
        BufferedImage scaled = new BufferedImage(resizedWidth, resizedHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = scaled.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, 0, 0, resizedWidth, resizedHeight, null);
        } finally { graphics.dispose(); }

        FloatBuffer tensor = FloatBuffer.allocate(3 * width * height);
        int plane = width * height;
        for (int y = 0; y < resizedHeight; y++) for (int x = 0; x < resizedWidth; x++) {
            int rgb = scaled.getRGB(x, y);
            int i = (y + top) * width + x + left;
            tensor.put(i, (((rgb >>> 16) & 0xff) - 127.5f) / 127.5f); // R
            tensor.put(plane + i, (((rgb >>> 8) & 0xff) - 127.5f) / 127.5f); // G
            tensor.put(2 * plane + i, (((rgb) & 0xff) - 127.5f) / 127.5f); // B
        }
        scaled.flush();
        tensor.rewind();
        return new MattingInput(tensor, source.getWidth(), source.getHeight(), resizedWidth, resizedHeight,
                width, height, left, top);
    }
}
