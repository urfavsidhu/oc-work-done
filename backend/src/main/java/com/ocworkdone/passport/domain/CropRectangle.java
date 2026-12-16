package com.ocworkdone.passport.domain;

/** Pixel coordinates in an EXIF-normalized source image; right and bottom edges are exclusive. */
public record CropRectangle(int x, int y, int width, int height) {
    public int right() { return Math.addExact(x, width); }
    public int bottom() { return Math.addExact(y, height); }
    public double aspectRatio() { return (double) width / height; }
    public boolean fitsWithin(int sourceWidth, int sourceHeight) {
        return x >= 0 && y >= 0 && width > 0 && height > 0
                && (long)x + width <= sourceWidth && (long)y + height <= sourceHeight;
    }
}
