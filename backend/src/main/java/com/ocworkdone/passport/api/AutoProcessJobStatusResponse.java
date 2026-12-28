package com.ocworkdone.passport.api;

import java.util.List;

public record AutoProcessJobStatusResponse(String jobId, String status, List<ProcessingStepResponse> steps,
                                           String errorCode, String message, CropFailureResponse failure) { }
