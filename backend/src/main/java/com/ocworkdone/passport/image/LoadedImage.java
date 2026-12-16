package com.ocworkdone.passport.image;

import java.awt.image.BufferedImage;

/** Decoded, EXIF-normalized RGB pixels. Callers own the returned raster. */
public record LoadedImage(BufferedImage image, String format) { }
