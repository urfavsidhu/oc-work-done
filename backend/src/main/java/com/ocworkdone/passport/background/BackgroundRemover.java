package com.ocworkdone.passport.background;

import java.awt.Color;
import java.awt.image.BufferedImage;

/** Removes a portrait background and composites it over the requested solid color. */
public interface BackgroundRemover {
    BufferedImage remove(BufferedImage input, Color backgroundColor);
}
