package com.ocworkdone.passport.image;

public record ImageLimits(long maximumEncodedBytes, int maximumWidth, int maximumHeight, long maximumPixels) {
    public ImageLimits {
        if (maximumEncodedBytes < 1 || maximumWidth < 1 || maximumHeight < 1 || maximumPixels < 1) {
            throw new IllegalArgumentException("Image limits must be positive");
        }
    }

    public static ImageLimits defaults() { return new ImageLimits(20L * 1024 * 1024, 8000, 8000, 40_000_000); }
}
