package com.ocworkdone.passport.application;

public enum ProcessingStage {
    VALIDATE_UPLOAD,
    NORMALIZE_ORIENTATION,
    DETECT_FACE,
    CALCULATE_FRAMING,
    CROP_PHOTO,
    REMOVE_BACKGROUND,
    APPLY_BACKGROUND_COLOR,
    RENDER_PHOTO,
    ARRANGE_A4,
    PREPARE_PREVIEW
}
