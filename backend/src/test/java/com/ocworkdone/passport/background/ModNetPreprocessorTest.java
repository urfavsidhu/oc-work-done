package com.ocworkdone.passport.background;

import org.junit.jupiter.api.Test;
import java.awt.Color;
import java.awt.image.BufferedImage;
import static org.junit.jupiter.api.Assertions.*;

class ModNetPreprocessorTest {
    @Test void usesRgbNchwValuesAndStrideAlignedAspectPreservingDimensions() {
        BufferedImage image = new BufferedImage(413, 531, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++)
            image.setRGB(x, y, new Color(255, 127, 0).getRGB());
        MattingInput input = new ModNetPreprocessor().prepare(image);
        assertEquals(416, input.inferenceWidth());
        assertEquals(512, input.inferenceHeight());
        assertEquals((double) 413 / 531, (double) input.resizedWidth() / input.resizedHeight(), 0.002);
        assertEquals(9, input.leftPadding());
        int plane = input.inferenceWidth() * input.inferenceHeight();
        int pixel = input.leftPadding();
        assertEquals(1, input.tensor().get(pixel), 0.001);
        assertEquals((127 - 127.5) / 127.5, input.tensor().get(plane + pixel), 0.01);
        assertEquals(-1, input.tensor().get(2 * plane + pixel), 0.001);
        image.flush();
    }
}
