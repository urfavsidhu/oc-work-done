package com.ocworkdone.passport.domain;

import com.ocworkdone.passport.face.*;
import java.util.*;

/** Pure geometry. Face size drives portrait framing; its box is never reused as the crop itself. */
public final class CropCalculator {
    private final CropFraming framing;
    public CropCalculator(CropFraming framing) { this.framing = framing; }

    public CropResult calculate(int sourceWidth, int sourceHeight, FaceDetectionResult detection, PhotoPreset preset, Integer selectedFaceIndex) {
        if (sourceWidth < 1 || sourceHeight < 1) return failure(CropStatus.INVALID_CROP_REGION, ProcessingWarning.INVALID_CROP_REGION);
        if (detection.status() == FaceDetectionStatus.NO_FACE) return failure(CropStatus.NO_FACE_DETECTED, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        if (detection.status() == FaceDetectionStatus.LOW_CONFIDENCE) return failure(CropStatus.LOW_CONFIDENCE, ProcessingWarning.LOW_DETECTION_CONFIDENCE, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        if (detection.status() == FaceDetectionStatus.MULTIPLE_FACES && selectedFaceIndex == null)
            return failure(CropStatus.MULTIPLE_FACES, ProcessingWarning.MULTIPLE_FACES_REQUIRE_SELECTION, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        int index = selectedFaceIndex == null ? 0 : selectedFaceIndex;
        if (index < 0 || index >= detection.faces().size()) return failure(CropStatus.INVALID_CROP_REGION, ProcessingWarning.INVALID_CROP_REGION);
        FaceDetection face = detection.faces().get(index); CropRectangle box = face.bounds();
        if (!box.fitsWithin(sourceWidth, sourceHeight)) return failure(CropStatus.INVALID_CROP_REGION, ProcessingWarning.INVALID_CROP_REGION);
        if (face.confidence() < framing.minimumConfidence()) return failure(CropStatus.LOW_CONFIDENCE, ProcessingWarning.LOW_DETECTION_CONFIDENCE, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        if (sourceWidth < preset.outputWidthPixels() || sourceHeight < preset.outputHeightPixels())
            return failure(CropStatus.INSUFFICIENT_SOURCE_RESOLUTION, ProcessingWarning.INSUFFICIENT_SOURCE_RESOLUTION, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        if (box.height() < framing.minimumFacePixels()) return failure(CropStatus.FACE_TOO_SMALL, ProcessingWarning.FACE_TOO_SMALL, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        double aspect = preset.targetAspectRatio();
        int cropHeight = Math.max((int)Math.ceil(box.height()/framing.faceHeightFraction()), Math.max(preset.outputHeightPixels(), framing.minimumCropHeight()));
        int cropWidth = (int)Math.ceil(cropHeight*aspect);
        if (cropWidth < framing.minimumCropWidth() || cropHeight < framing.minimumCropHeight()
                || cropWidth < preset.outputWidthPixels() || cropHeight < preset.outputHeightPixels())
            return failure(CropStatus.INSUFFICIENT_SOURCE_RESOLUTION, ProcessingWarning.INSUFFICIENT_SOURCE_RESOLUTION, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        if (cropWidth > sourceWidth || cropHeight > sourceHeight)
            return failure(CropStatus.INSUFFICIENT_FRAMING, ProcessingWarning.INSUFFICIENT_FRAMING, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        double centerX = box.x() + box.width()/2.0;
        int desiredX = (int)Math.round(centerX - cropWidth/2.0);
        int desiredY = (int)Math.floor(box.y() - cropHeight*framing.headroomFraction());
        int x = Math.max(0, Math.min(sourceWidth - cropWidth, desiredX));
        int y = Math.max(0, Math.min(sourceHeight - cropHeight, desiredY));
        if (box.x() < x || box.y() < y || box.right() > x + cropWidth || box.bottom() > y + cropHeight)
            return failure(CropStatus.INSUFFICIENT_FRAMING, ProcessingWarning.INSUFFICIENT_FRAMING, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        double actualHeadroom = box.y() - y;
        if (actualHeadroom < cropHeight * framing.minimumHeadroomFraction())
            return failure(CropStatus.INSUFFICIENT_FRAMING, ProcessingWarning.INSUFFICIENT_FRAMING, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        return new CropResult(CropStatus.SUCCESS, new CropRectangle(x,y,cropWidth,cropHeight), List.of());
    }

    public CropResult validateManual(CropRectangle crop, int sourceWidth, int sourceHeight, PhotoPreset preset) {
        if (crop == null || sourceWidth < 1 || sourceHeight < 1 || !crop.fitsWithin(sourceWidth, sourceHeight))
            return failure(CropStatus.INVALID_CROP_REGION, ProcessingWarning.INVALID_CROP_REGION, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        double ratioError = Math.abs(crop.aspectRatio() - preset.targetAspectRatio()) / preset.targetAspectRatio();
        if (ratioError > 0.005) return failure(CropStatus.INVALID_CROP_REGION, ProcessingWarning.ASPECT_RATIO_MISMATCH, ProcessingWarning.MANUAL_ADJUSTMENT_REQUIRED);
        if (crop.width() < framing.minimumCropWidth() || crop.height() < framing.minimumCropHeight()
                || crop.width() < preset.outputWidthPixels() || crop.height() < preset.outputHeightPixels())
            return failure(CropStatus.INSUFFICIENT_SOURCE_RESOLUTION, ProcessingWarning.INSUFFICIENT_SOURCE_RESOLUTION);
        return new CropResult(CropStatus.SUCCESS, crop, List.of());
    }
    private static CropResult failure(CropStatus status, ProcessingWarning... warnings) { return new CropResult(status, null, List.of(warnings)); }
}
