package com.ocworkdone.passport.face;

import java.awt.image.BufferedImage;

public interface FaceDetector { FaceDetectionResult detect(BufferedImage normalizedImage); }
