package com.ocworkdone.passport.application;

import com.ocworkdone.passport.face.FaceDetectionResult;
import com.ocworkdone.passport.face.FaceDetector;
import com.ocworkdone.passport.face.FaceDetectorUnavailableException;
import java.awt.image.BufferedImage;

/** Safe default until a reviewed native adapter and local model are configured. */
public final class UnavailableFaceDetector implements FaceDetector {
    @Override public FaceDetectionResult detect(BufferedImage normalizedImage) { throw new FaceDetectorUnavailableException(); }
}
