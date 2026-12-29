package com.ocworkdone.passport.face;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.awt.geom.AffineTransform;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YuNetFaceDetectorTest {
    @Test
    void verifiedModelCanRunRepeatedlyAndReportsNoFaceForBlankImage() throws Exception {
        String configuredPath = System.getProperty("oc.work.done.yunet.path", "");
        Assumptions.assumeTrue(!configuredPath.isBlank() && Files.isRegularFile(Path.of(configuredPath)),
                "Install the pinned YuNet model and pass -Doc.work.done.yunet.path to run real inference.");
        YuNetFaceDetector detector = new YuNetFaceDetector(configuredPath);
        BufferedImage blank = new BufferedImage(1400, 2100, BufferedImage.TYPE_INT_RGB);
        var graphics = blank.createGraphics();
        try {
            graphics.setColor(new Color(118, 127, 130));
            graphics.fillRect(0, 0, blank.getWidth(), blank.getHeight());
        } finally {
            graphics.dispose();
        }
        try {
            assertEquals(FaceDetectionStatus.NO_FACE, detector.detect(blank).status());
            var repeated = detector.detect(blank);
            assertNotNull(repeated);
            assertEquals(FaceDetectionStatus.NO_FACE, repeated.status());
            assertEquals(0, repeated.faces().size());
        } finally {
            blank.flush();
            detector.close();
        }
    }

    @Test
    void publicDomainPortraitIsDetectedAndModerateRollIsCorrectedAndRedetected() throws Exception {
        String configuredPath = System.getProperty("oc.work.done.yunet.path", "");
        Assumptions.assumeTrue(!configuredPath.isBlank() && Files.isRegularFile(Path.of(configuredPath)),
                "Install the pinned YuNet model and pass -Doc.work.done.yunet.path to run real inference.");
        Path fixture = Path.of("..", "test-fixtures", "straightening", "public-domain-frontal-portrait.jpg");
        Assumptions.assumeTrue(Files.isRegularFile(fixture), "The documented public-domain portrait fixture is required.");
        BufferedImage portrait = ImageIO.read(fixture.toFile());
        YuNetFaceDetector detector = new YuNetFaceDetector(configuredPath);
        try {
            FaceDetectionResult initial = detector.detect(portrait);
            assertEquals(FaceDetectionStatus.DETECTED, initial.status(), "The real portrait should produce one confident face.");
            assertTrue(initial.faces().getFirst().landmarks().stream().anyMatch(point -> point.name().equals("leftEye")));
            assertTrue(initial.faces().getFirst().landmarks().stream().anyMatch(point -> point.name().equals("rightEye")));

            BufferedImage tilted = rotateExpanded(portrait, 20);
            try {
                FaceDetectionResult tiltedDetections = detector.detect(tilted);
                assertEquals(FaceDetectionStatus.DETECTED, tiltedDetections.status());
                var analyzer = new FaceRollAnalyzer(HeadStraighteningPolicy.defaults());
                double sourceRoll = analyzer.analyze(initial.faces().getFirst()).degrees();
                double tiltedRoll = analyzer.analyze(tiltedDetections.faces().getFirst()).degrees();
                var straightener = new com.ocworkdone.passport.application.FaceStraightener(
                        detector, analyzer, new com.ocworkdone.passport.image.ExpandedImageRotator());
                var corrected = straightener.straighten(tilted, tiltedDetections, 0);
                try {
                    assertTrue(corrected.rotated(), "The visibly rotated portrait should be deskewed; measured roll="
                            + corrected.measuredRollDegrees() + ", source roll=" + sourceRoll
                            + ", measured tilted roll=" + tiltedRoll + ", failure=" + corrected.failureCode());
                    assertEquals(FaceDetectionStatus.DETECTED, corrected.detections().status());
                    assertTrue(Math.abs(analyzer.analyze(corrected.detections().faces().get(corrected.selectedFaceIndex())).degrees()) <= 3.0);
                } finally {
                    if (corrected.rotated()) corrected.image().flush();
                }
            } finally {
                tilted.flush();
            }
        } finally {
            portrait.flush();
            detector.close();
        }
    }

    private static BufferedImage rotateExpanded(BufferedImage source, double degrees) {
        double radians = Math.toRadians(degrees);
        int width = (int) Math.ceil(Math.abs(source.getWidth() * Math.cos(radians)) + Math.abs(source.getHeight() * Math.sin(radians)));
        int height = (int) Math.ceil(Math.abs(source.getHeight() * Math.cos(radians)) + Math.abs(source.getWidth() * Math.sin(radians)));
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setColor(java.awt.Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            AffineTransform transform = new AffineTransform();
            transform.translate(width / 2.0, height / 2.0);
            transform.rotate(radians);
            transform.translate(-source.getWidth() / 2.0, -source.getHeight() / 2.0);
            graphics.drawImage(source, transform, null);
        } finally {
            graphics.dispose();
        }
        return result;
    }
}
