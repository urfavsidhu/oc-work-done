package com.ocworkdone.passport.background;

import java.awt.Color;
import java.awt.image.BufferedImage;

/** Applies a soft alpha matte onto a solid background without changing output dimensions. */
final class AlphaCompositor {
    BufferedImage composite(BufferedImage foreground, Color background) {
        BufferedImage output = new BufferedImage(foreground.getWidth(), foreground.getHeight(), BufferedImage.TYPE_INT_RGB);
        int bg = background.getRGB();
        for (int y = 0; y < foreground.getHeight(); y++) for (int x = 0; x < foreground.getWidth(); x++) {
            int source = foreground.getRGB(x, y);
            float alpha = ((source >>> 24) & 255) / 255f;
            int red = Math.round(((source >>> 16) & 255) * alpha + ((bg >>> 16) & 255) * (1 - alpha));
            int green = Math.round(((source >>> 8) & 255) * alpha + ((bg >>> 8) & 255) * (1 - alpha));
            int blue = Math.round((source & 255) * alpha + (bg & 255) * (1 - alpha));
            output.setRGB(x, y, (red << 16) | (green << 8) | blue);
        }
        return output;
    }

    BufferedImage foreground(BufferedImage input, AlphaMatte matte) {
        if (input.getWidth() != matte.width() || input.getHeight() != matte.height())
            throw new IllegalArgumentException("Matte dimensions must match the source image.");
        BufferedImage output = new BufferedImage(input.getWidth(), input.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < input.getHeight(); y++) for (int x = 0; x < input.getWidth(); x++) {
            int index = y * input.getWidth() + x;
            int rgb = input.getRGB(x, y) & 0x00ffffff;
            int alpha = Math.round(Math.max(0f, Math.min(1f, matte.values()[index])) * 255);
            output.setRGB(x, y, (alpha << 24) | rgb);
        }
        return output;
    }

    BufferedImage composite(BufferedImage input, AlphaMatte matte, Color background) {
        if (input.getWidth() != matte.width() || input.getHeight() != matte.height())
            throw new IllegalArgumentException("Matte dimensions must match the source image.");
        BufferedImage output = new BufferedImage(input.getWidth(), input.getHeight(), BufferedImage.TYPE_INT_RGB);
        int bg = background.getRGB();
        for (int y = 0; y < input.getHeight(); y++) for (int x = 0; x < input.getWidth(); x++) {
            int index = y * input.getWidth() + x;
            int source = input.getRGB(x, y);
            float alpha = matte.values()[index];
            int red = Math.round(((source >>> 16) & 255) * alpha + ((bg >>> 16) & 255) * (1 - alpha));
            int green = Math.round(((source >>> 8) & 255) * alpha + ((bg >>> 8) & 255) * (1 - alpha));
            int blue = Math.round((source & 255) * alpha + (bg & 255) * (1 - alpha));
            output.setRGB(x, y, (red << 16) | (green << 8) | blue);
        }
        return output;
    }
}
