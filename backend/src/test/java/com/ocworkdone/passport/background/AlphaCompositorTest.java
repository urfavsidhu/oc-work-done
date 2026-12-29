package com.ocworkdone.passport.background;

import org.junit.jupiter.api.Test;
import java.awt.Color;
import java.awt.image.BufferedImage;
import static org.junit.jupiter.api.Assertions.*;

class AlphaCompositorTest {
    @Test void createsReusableTransparentForegroundAndCompositesItOverDifferentColors() {
        BufferedImage source = new BufferedImage(2, 1, BufferedImage.TYPE_INT_RGB);
        source.setRGB(0, 0, Color.WHITE.getRGB());
        source.setRGB(1, 0, Color.BLACK.getRGB());
        AlphaCompositor compositor = new AlphaCompositor();
        BufferedImage foreground = compositor.foreground(source, new AlphaMatte(new float[]{1f, 0.5f}, 2, 1));
        BufferedImage blue = compositor.composite(foreground, Color.BLUE);
        BufferedImage white = compositor.composite(foreground, Color.WHITE);
        assertEquals(255, (foreground.getRGB(0, 0) >>> 24) & 255);
        assertEquals(128, (foreground.getRGB(1, 0) >>> 24) & 255);
        assertEquals(Color.WHITE.getRGB() & 0xFFFFFF, blue.getRGB(0, 0) & 0xFFFFFF);
        assertNotEquals(blue.getRGB(1, 0), white.getRGB(1, 0));
        assertEquals(2, blue.getWidth());
        source.flush(); foreground.flush(); blue.flush(); white.flush();
    }

    @Test void compositesSoftAlphaWithoutChangingDimensions() {
        BufferedImage source = new BufferedImage(2, 1, BufferedImage.TYPE_INT_RGB);
        source.setRGB(0, 0, Color.WHITE.getRGB());
        source.setRGB(1, 0, Color.BLACK.getRGB());
        BufferedImage output = new AlphaCompositor().composite(source,
                new AlphaMatte(new float[]{1f, 0.5f}, 2, 1), Color.BLUE);
        assertEquals(2, output.getWidth());
        assertEquals(1, output.getHeight());
        assertEquals(Color.WHITE.getRGB() & 0xFFFFFF, output.getRGB(0, 0) & 0xFFFFFF);
        assertEquals(new Color(0, 0, 128).getRGB() & 0xFFFFFF, output.getRGB(1, 0) & 0xFFFFFF);
        source.flush(); output.flush();
    }
}
