package com.ocworkdone.passport.image;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/** Rotates pixels into an expanded canvas and exposes the source-to-output transform. */
public final class ExpandedImageRotator {
    public RotationResult rotate(BufferedImage source, double clockwiseDegrees) {
        if (source == null || source.getWidth() < 1 || source.getHeight() < 1 || !Double.isFinite(clockwiseDegrees)) {
            throw new IllegalArgumentException("A non-empty image and finite rotation angle are required.");
        }
        double radians = Math.toRadians(clockwiseDegrees);
        double cosine = Math.abs(Math.cos(radians));
        double sine = Math.abs(Math.sin(radians));
        int width = Math.max(1, (int) Math.ceil(source.getWidth() * cosine + source.getHeight() * sine));
        int height = Math.max(1, (int) Math.ceil(source.getHeight() * cosine + source.getWidth() * sine));
        double offsetX = (width - source.getWidth()) / 2.0;
        double offsetY = (height - source.getHeight()) / 2.0;

        AffineTransform transform = new AffineTransform();
        transform.translate(width / 2.0, height / 2.0);
        transform.rotate(radians);
        transform.translate(-source.getWidth() / 2.0, -source.getHeight() / 2.0);

        BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = output.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, transform, null);
        } catch (RuntimeException exception) {
            output.flush();
            throw exception;
        } finally {
            graphics.dispose();
        }
        return new RotationResult(output, transform, offsetX, offsetY);
    }

    public record RotationResult(BufferedImage image, AffineTransform sourceToOutput, double offsetX, double offsetY) {
        public RotationResult {
            if (image == null || sourceToOutput == null) throw new IllegalArgumentException("Rotated image and transform are required.");
            sourceToOutput = new AffineTransform(sourceToOutput);
        }

        public Point2D transform(Point2D sourcePoint) {
            return sourceToOutput.transform(sourcePoint, null);
        }
    }
}
