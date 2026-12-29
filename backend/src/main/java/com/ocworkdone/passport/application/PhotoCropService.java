package com.ocworkdone.passport.application;

import com.ocworkdone.passport.domain.*;
import com.ocworkdone.passport.face.FaceDetectionResult;
import com.ocworkdone.passport.image.ImageLoader;
import com.ocworkdone.passport.image.LoadedImage;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;

/** Framework-independent orchestration for preview-free local crop generation. */
public final class PhotoCropService {
    private final ImageLoader loader; private final com.ocworkdone.passport.face.FaceDetector detector; private final CropCalculator calculator;
    public PhotoCropService(ImageLoader loader, com.ocworkdone.passport.face.FaceDetector detector, CropCalculator calculator) {
        this.loader=loader; this.detector=detector; this.calculator=calculator;
    }
    public CropResult detectCrop(LoadedImage image, PhotoPreset preset, Integer selectedFaceIndex) {
        return calculateCrop(image, detectFaces(image), preset, selectedFaceIndex);
    }
    public FaceDetectionResult detectFaces(LoadedImage image) { return detector.detect(image.image()); }
    public FaceDetectionResult detectFaces(BufferedImage image) { return detector.detect(image); }
    public CropResult calculateCrop(LoadedImage image, FaceDetectionResult detection, PhotoPreset preset, Integer selectedFaceIndex) {
        return calculator.calculate(image.image().getWidth(),image.image().getHeight(),detection,preset,selectedFaceIndex);
    }
    public CropResult calculateCrop(BufferedImage image, FaceDetectionResult detection, PhotoPreset preset, Integer selectedFaceIndex) {
        return calculator.calculate(image.getWidth(), image.getHeight(), detection, preset, selectedFaceIndex);
    }
    public CropResult validateManualCrop(LoadedImage image, CropRectangle crop, PhotoPreset preset) {
        return calculator.validateManual(crop,image.image().getWidth(),image.image().getHeight(),preset);
    }
    public BufferedImage render(BufferedImage source, CropRectangle crop, PhotoPreset preset) {
        if (!crop.fitsWithin(source.getWidth(),source.getHeight())) throw new IllegalArgumentException("Crop must fit within the normalized source image");
        BufferedImage output=new BufferedImage(preset.outputWidthPixels(),preset.outputHeightPixels(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=output.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(source,0,0,preset.outputWidthPixels(),preset.outputHeightPixels(),crop.x(),crop.y(),crop.right(),crop.bottom(),null);
        } finally { g.dispose(); }
        return output;
    }
    public void writeJpeg(BufferedImage result, OutputStream output) throws IOException { ImageIO.write(result,"jpeg",output); }
}
