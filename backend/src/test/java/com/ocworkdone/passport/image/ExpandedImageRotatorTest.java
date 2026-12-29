package com.ocworkdone.passport.image;

import org.junit.jupiter.api.Test;
import java.awt.Color;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ExpandedImageRotatorTest {
    private final ExpandedImageRotator rotator = new ExpandedImageRotator();

    @Test void expandsCanvasAndMapsAllSourceCornersInsideIt() {
        BufferedImage source = new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB);
        try {
            source.setRGB(0, 0, Color.BLACK.getRGB());
            var result = rotator.rotate(source, 12.0);
            try {
                assertTrue(result.image().getWidth() > source.getWidth());
                assertTrue(result.image().getHeight() > source.getHeight());
                List<Point2D> corners = List.of(new Point2D.Double(0, 0), new Point2D.Double(200, 0),
                        new Point2D.Double(0, 100), new Point2D.Double(200, 100));
                for (Point2D corner : corners) {
                    Point2D mapped = result.transform(corner);
                    assertTrue(mapped.getX() >= -0.001 && mapped.getX() <= result.image().getWidth() + 0.001);
                    assertTrue(mapped.getY() >= -0.001 && mapped.getY() <= result.image().getHeight() + 0.001);
                }
            } finally { result.image().flush(); }
        } finally { source.flush(); }
    }

    @Test void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> rotator.rotate(null, 5));
        assertThrows(IllegalArgumentException.class, () -> rotator.rotate(new BufferedImage(1, 1, 1), Double.NaN));
    }
}
