package com.ocworkdone.passport.domain;

import com.ocworkdone.passport.face.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CropCalculatorTest {
    private final CropCalculator calculator = new CropCalculator(CropFraming.defaults());
    private final PhotoPreset preset = PhotoPreset.defaultPassport();
    private FaceDetection face(int x,int y,int w,int h,double confidence) {
        return new FaceDetection(new CropRectangle(x,y,w,h),confidence,List.of(
                new FaceLandmark("rightEye",x+w*.25,y+h*.35), new FaceLandmark("leftEye",x+w*.75,y+h*.35)));
    }
    private FaceDetectionResult one(FaceDetection f) { return new FaceDetectionResult(FaceDetectionStatus.DETECTED,List.of(f)); }

    @Test void defaultPresetRoundsToSpecifiedPixels() { assertEquals(413,preset.outputWidthPixels()); assertEquals(531,preset.outputHeightPixels()); assertEquals(7.0/9.0,preset.targetAspectRatio(),1e-9); }
    @Test void alternativePresetUsesSameGeometryRules() {
        PhotoPreset square = new PhotoPreset("square","Square",new BigDecimal("50"),new BigDecimal("50"),300);
        assertEquals(591,square.outputWidthPixels()); assertEquals(591,square.outputHeightPixels());
        CropResult result=calculator.calculate(1600,1600,one(face(600,350,300,350,.95)),square,null);
        assertTrue(result.successful()); assertEquals(1.0,result.crop().aspectRatio(),.005);
    }
    @Test void portraitAndFullBodyInputsProduceSameFramingFromFace() {
        CropResult standard=calculator.calculate(1200,1800,one(face(450,400,300,420,.98)),preset,null);
        CropResult fullBody=calculator.calculate(1200,4000,one(face(450,400,300,420,.98)),preset,null);
        assertTrue(standard.successful()); assertTrue(fullBody.successful()); assertEquals(standard.crop(),fullBody.crop());
        assertTrue(standard.crop().height()>420);
        assertTrue(standard.crop().y() <= 400 - Math.round(420 * 0.30), "Crop should reserve hair and headroom above the detected face");
        assertTrue(standard.crop().y() + standard.crop().height() >= 400 + 420 + Math.round(420 * 0.60),
                "Crop should include neck and upper-shoulder context below the face");
    }
    @Test void landscapeSourceCanYieldPortraitCrop() {
        CropResult result=calculator.calculate(3000,2000,one(face(1400,500,250,330,.97)),preset,null);
        assertTrue(result.successful()); assertEquals(7.0/9.0,result.crop().aspectRatio(),.002);
    }
    @Test void handlesSeveralSourceResolutions() {
        for (int[] dims : List.of(new int[]{900,1400},new int[]{2000,3000},new int[]{4000,6000})) {
            CropResult r=calculator.calculate(dims[0],dims[1],one(face(dims[0]/2-100, dims[1]/4,200,260,.98)),preset,null);
            assertTrue(r.successful(),java.util.Arrays.toString(dims));
        }
    }
    @Test void repositionsSideAndBottomCropsWithoutClippingButRejectsLostHeadroom() {
        CropResult left = calculator.calculate(1200, 1600, one(face(10,500,140,180,.98)), preset, null);
        CropResult right = calculator.calculate(1200, 1600, one(face(1000,500,140,180,.98)), preset, null);
        CropResult top = calculator.calculate(1200, 1600, one(face(500,10,140,180,.98)), preset, null);
        CropResult bottom = calculator.calculate(1200, 1600, one(face(500,1350,140,180,.98)), preset, null);
        assertTrue(left.successful()); assertEquals(0, left.crop().x());
        assertTrue(right.successful()); assertTrue(right.crop().right() <= 1200);
        assertEquals(CropStatus.INSUFFICIENT_FRAMING, top.status());
        assertTrue(bottom.successful()); assertTrue(bottom.crop().bottom() <= 1600);
    }

    @Test void reportsLowResolutionSeparatelyFromInsufficientFraming() {
        assertEquals(CropStatus.INSUFFICIENT_SOURCE_RESOLUTION,
                calculator.calculate(400, 900, one(face(130, 150, 140, 180, .98)), preset, null).status());
    }
    @Test void explicitFailureStatesRequireManualCropOrFaceSelection() {
        assertEquals(CropStatus.NO_FACE_DETECTED,calculator.calculate(1200,1600,new FaceDetectionResult(FaceDetectionStatus.NO_FACE,List.of()),preset,null).status());
        var many=new FaceDetectionResult(FaceDetectionStatus.MULTIPLE_FACES,List.of(face(450,400,250,330,.98),face(750,400,250,330,.96)));
        assertEquals(CropStatus.MULTIPLE_FACES,calculator.calculate(1600,1800,many,preset,null).status());
        assertTrue(calculator.calculate(1600,1800,many,preset,1).successful());
        assertEquals(CropStatus.LOW_CONFIDENCE,calculator.calculate(1200,1600,one(face(450,400,200,260,.5)),preset,null).status());
        assertEquals(CropStatus.FACE_TOO_SMALL,calculator.calculate(1200,1600,one(face(550,500,70,30,.98)),preset,null).status());
    }
    @Test void rejectsInsufficientSourcePixels() {
        assertEquals(CropStatus.INSUFFICIENT_SOURCE_RESOLUTION,calculator.validateManual(new CropRectangle(0,0,300,386),1000,1000,preset).status());
    }
    @Test void validatesManualBoundsAspectAndResolution() {
        assertEquals(CropStatus.INVALID_CROP_REGION,calculator.validateManual(new CropRectangle(900,900,500,600),1200,1600,preset).status());
        assertEquals(CropStatus.INVALID_CROP_REGION,calculator.validateManual(new CropRectangle(-1,0,700,900),1200,1600,preset).status());
        assertEquals(CropStatus.INVALID_CROP_REGION,calculator.validateManual(new CropRectangle(0,0,0,900),1200,1600,preset).status());
        assertEquals(CropStatus.INVALID_CROP_REGION,calculator.validateManual(new CropRectangle(0,0,500,500),1200,1600,preset).status());
        assertTrue(calculator.validateManual(new CropRectangle(100,100,700,900),1200,1600,preset).successful());
    }
}
