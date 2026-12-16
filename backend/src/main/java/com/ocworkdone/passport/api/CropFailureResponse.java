package com.ocworkdone.passport.api;

import java.util.List;

public record CropFailureResponse(String code, String message, String status,
                                  List<String> warnings, List<FaceDetectionDto> detections) {
    public CropFailureResponse { warnings = List.copyOf(warnings); detections = List.copyOf(detections); }
}
