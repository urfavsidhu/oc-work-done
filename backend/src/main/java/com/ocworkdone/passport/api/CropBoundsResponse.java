package com.ocworkdone.passport.api;

/** Crop rectangle in the EXIF-normalized source image, top-left origin, right/bottom exclusive. */
public record CropBoundsResponse(int x, int y, int width, int height) { }
