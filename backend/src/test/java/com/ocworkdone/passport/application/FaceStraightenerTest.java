package com.ocworkdone.passport.application;

import com.ocworkdone.passport.domain.CropRectangle;
import com.ocworkdone.passport.face.*;
import com.ocworkdone.passport.image.ExpandedImageRotator;
import org.junit.jupiter.api.Test;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class FaceStraightenerTest {
    private final HeadStraighteningPolicy policy = HeadStraighteningPolicy.defaults();
    private final ExpandedImageRotator rotator = new ExpandedImageRotator();

    @Test void rotatesModerateRollThenUsesFreshDetection() {
        BufferedImage source = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        FaceDetection tilted = face(200, 200, 200, 250, 10);
        var transform = rotator.rotate(source, -10);
        Point2D center = transform.transform(new Point2D.Double(300, 325));
        transform.image().flush();
        FaceDetection aligned = face((int) Math.round(center.getX() - 100), (int) Math.round(center.getY() - 125), 200, 250, 0);
        AtomicInteger calls = new AtomicInteger();
        FaceDetector detector = ignored -> {
            calls.incrementAndGet();
            return new FaceDetectionResult(FaceDetectionStatus.DETECTED, List.of(aligned));
        };
        FaceStraightener straightener = new FaceStraightener(detector, new FaceRollAnalyzer(policy), rotator);
        FaceDetectionResult initial = new FaceDetectionResult(FaceDetectionStatus.DETECTED, List.of(tilted));
        try {
            FaceStraightener.StraighteningResult result = straightener.straighten(source, initial, null);
            assertNull(result.failureCode());
            assertTrue(result.rotated());
            assertEquals(FaceDetectionStatus.DETECTED, result.detections().status());
            assertEquals(1, calls.get(), "The rotated image must be detected again.");
            assertNotSame(source, result.image());
            result.image().flush();
        } finally { source.flush(); }
    }

    @Test void refusesExtremeRollWithoutCroppingOrClipping() {
        BufferedImage source = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        AtomicInteger calls = new AtomicInteger();
        FaceStraightener straightener = new FaceStraightener(image -> {
            calls.incrementAndGet();
            return new FaceDetectionResult(FaceDetectionStatus.DETECTED, List.of(face(200, 200, 200, 250, 31)));
        }, new FaceRollAnalyzer(policy), rotator);
        try {
            var result = straightener.straighten(source,
                    new FaceDetectionResult(FaceDetectionStatus.DETECTED, List.of(face(200, 200, 200, 250, 31))), null);
            assertEquals("EXCESSIVE_HEAD_TILT", result.failureCode());
            assertFalse(result.rotated());
            assertEquals(0, calls.get());
        } finally { source.flush(); }
    }

    @Test void refusesAmbiguousInitialMultipleFacesWithoutArbitrarySelection() {
        BufferedImage source = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        AtomicInteger calls = new AtomicInteger();
        FaceStraightener straightener = new FaceStraightener(image -> {
            calls.incrementAndGet();
            return new FaceDetectionResult(FaceDetectionStatus.NO_FACE, List.of());
        }, new FaceRollAnalyzer(policy), rotator);
        try {
            var result = straightener.straighten(source, new FaceDetectionResult(FaceDetectionStatus.MULTIPLE_FACES,
                    List.of(face(100, 200, 200, 250, 10), face(350, 200, 200, 250, 0))), null);
            assertEquals("MULTIPLE_FACES_DETECTED", result.failureCode());
            assertEquals(0, calls.get());
        } finally { source.flush(); }
    }

    @Test void reportsMissingEyeLandmarksAsValidationFailure() {
        BufferedImage source = new BufferedImage(600, 800, BufferedImage.TYPE_INT_RGB);
        FaceDetection noEyes = new FaceDetection(new CropRectangle(200, 200, 200, 250), .98,
                List.of(new FaceLandmark("nose", 300, 330)));
        try {
            var result = new FaceStraightener(image -> fail("Missing landmarks must not trigger a second detector pass."),
                    new FaceRollAnalyzer(policy), rotator).straighten(source,
                    new FaceDetectionResult(FaceDetectionStatus.DETECTED, List.of(noEyes)), null);
            assertEquals("LOW_LANDMARK_CONFIDENCE", result.failureCode());
        } finally { source.flush(); }
    }

    private static FaceDetection face(int x, int y, int width, int height, double rollDegrees) {
        double eyeY = y + height * .32;
        double rightY = eyeY + Math.tan(Math.toRadians(rollDegrees)) * width * .6;
        return new FaceDetection(new CropRectangle(x, y, width, height), .98, List.of(
                new FaceLandmark("leftEye", x + width * .2, eyeY),
                new FaceLandmark("rightEye", x + width * .8, rightY),
                new FaceLandmark("nose", x + width * .5, y + height * .55),
                new FaceLandmark("rightMouthCorner", x + width * .35, y + height * .75),
                new FaceLandmark("leftMouthCorner", x + width * .65, y + height * .75)));
    }
}
