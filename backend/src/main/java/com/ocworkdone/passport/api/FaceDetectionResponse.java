package com.ocworkdone.passport.api;

import java.util.List;

public record FaceDetectionResponse(String status, int sourceWidth, int sourceHeight,
                                    List<FaceDetectionDto> detections, List<String> warnings) {
    public FaceDetectionResponse { detections = List.copyOf(detections); warnings = List.copyOf(warnings); }
}
