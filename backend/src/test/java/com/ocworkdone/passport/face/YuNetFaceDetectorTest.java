package com.ocworkdone.passport.face;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
}
