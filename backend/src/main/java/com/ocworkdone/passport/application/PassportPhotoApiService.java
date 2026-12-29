package com.ocworkdone.passport.application;

import com.ocworkdone.passport.api.*;
import com.ocworkdone.passport.domain.*;
import com.ocworkdone.passport.face.*;
import com.ocworkdone.passport.image.*;
import com.ocworkdone.passport.layout.*;
import com.ocworkdone.passport.background.BackgroundRemover;
import com.ocworkdone.passport.background.BackgroundRemovalStep;
import com.ocworkdone.shared.exceptions.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.Color;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class PassportPhotoApiService {
    private static final PhotoPreset DEFAULT_PRESET = PhotoPreset.defaultPassport();
    private static final long MAX_OUTPUT_PIXELS = 20_000_000L;
    private static final long MAX_LAYOUT_INPUT_PIXELS = 40_000_000L;
    private static final int MAX_LAYOUT_OUTPUT_BYTES = 32 * 1024 * 1024;
    private final ImageLoader imageLoader;
    private final PhotoCropService cropService;
    private final A4LayoutCalculator layoutCalculator;
    private final A4Renderer renderer;
    private final BackgroundRemover backgroundRemover;
    private final FaceStraightener faceStraightener;

    public PassportPhotoApiService(ImageLoader imageLoader, PhotoCropService cropService,
                                   A4LayoutCalculator layoutCalculator, A4Renderer renderer,
                                   BackgroundRemover backgroundRemover, FaceStraightener faceStraightener) {
        this.imageLoader=imageLoader; this.cropService=cropService; this.layoutCalculator=layoutCalculator; this.renderer=renderer;
        this.backgroundRemover=backgroundRemover; this.faceStraightener=faceStraightener;
    }

    public PresetListResponse presets() {
        return new PresetListResponse(List.of(new PhotoPresetDto(DEFAULT_PRESET.id(),DEFAULT_PRESET.displayName(),
                DEFAULT_PRESET.widthMillimeters(),DEFAULT_PRESET.heightMillimeters(),DEFAULT_PRESET.dpi(),
                DEFAULT_PRESET.outputWidthPixels(),DEFAULT_PRESET.outputHeightPixels(),DEFAULT_PRESET.targetAspectRatio())));
    }

    public FaceDetectionResponse detect(MultipartFile file) {
        LoadedImage loaded=load(file);
        try { return detectionResponse(loaded,cropService.detectFaces(loaded)); }
        finally { loaded.image().flush(); }
    }

    public CropOutcome crop(MultipartFile file, PassportCropRequest request) {
        if (request == null || request.mode() == null) throw badRequest("VALIDATION_FAILED","Crop mode is required.");
        PhotoPreset preset=resolvePreset(request.presetId());
        if (request.mode()==CropMode.MANUAL && request.manualCrop()==null)
            throw badRequest("MANUAL_CROP_REQUIRED","Manual crop coordinates are required for MANUAL mode.");
        if (request.mode()==CropMode.AUTO && request.manualCrop()!=null)
            throw badRequest("UNEXPECTED_MANUAL_CROP","manualCrop is only valid for MANUAL mode.");
        if (request.mode()==CropMode.MANUAL && request.selectedFaceIndex()!=null)
            throw badRequest("UNEXPECTED_FACE_SELECTION","selectedFaceIndex is only valid for AUTO mode.");
        LoadedImage loaded=load(file);
        BufferedImage workingImage = loaded.image();
        try {
            FaceDetectionResult detections=null;
            CropResult result;
            if (request.mode()==CropMode.MANUAL) {
                ManualCropRequest coordinates=request.manualCrop();
                CropRectangle crop=new CropRectangle(coordinates.x(),coordinates.y(),coordinates.width(),coordinates.height());
                result=cropService.validateManualCrop(loaded,crop,preset);
            } else {
                detections=cropService.detectFaces(workingImage);
                FaceStraightener.StraighteningResult straightened = faceStraightener.straighten(
                        workingImage, detections, request.selectedFaceIndex());
                if (straightened.failureCode() != null) {
                    return new CropOutcome(null, failure(straightened.failureCode(), straightened.failureCode(),
                            warningsFor(straightened.failureCode()), detections.faces()));
                }
                if (straightened.rotated()) workingImage = straightened.image();
                detections=straightened.detections();
                result=cropService.calculateCrop(workingImage,detections,preset,straightened.selectedFaceIndex());
            }
            if (!result.successful()) {
                String code = validationCode(result.status());
                return new CropOutcome(null, failure(code, code, warningCodes(result.warnings()),
                        detections==null?List.of():detections.faces()));
            }
            BufferedImage output=cropService.render(workingImage,result.crop(),preset);
            try {
                ByteArrayOutputStream bytes=new ByteArrayOutputStream(); cropService.writeJpeg(output,bytes);
                return new CropOutcome(bytes.toByteArray(),null);
            } catch(IOException exception) { throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,"IMAGE_ENCODING_FAILED","The cropped image could not be encoded."); }
            finally { output.flush(); }
        } finally {
            if (workingImage != loaded.image()) workingImage.flush();
            loaded.image().flush();
        }
    }

    public LayoutOutcome layout(List<MultipartFile> files, LayoutRequest request) {
        if (files==null || files.isEmpty()) throw badRequest("NO_PHOTOS","At least one cropped photo is required.");
        if (files.size()>25) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,"PHOTO_CAPACITY_EXCEEDED","At most 25 photos are accepted per sheet.");
        LayoutConfig config=layoutConfig(request);
        LayoutResult layout;
        try { layout=layoutCalculator.calculate(files.size(),config); }
        catch(LayoutValidationException exception) { throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,exception.code(),exception.getMessage()); }
        int outputWidth=A4LayoutCalculator.pixels(config.paperSize().widthMillimeters(),config.dpi());
        int outputHeight=A4LayoutCalculator.pixels(config.paperSize().heightMillimeters(),config.dpi());
        if(outputWidth>8000||outputHeight>8000||(long)outputWidth*outputHeight>MAX_OUTPUT_PIXELS)
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,"LAYOUT_OUTPUT_TOO_LARGE","The configured sheet exceeds the output raster limit.");

        List<BufferedImage> photos=new ArrayList<>(files.size());
        long totalPhotoPixels=0;
        try {
            for(MultipartFile file:files) {
                LoadedImage loaded=load(file); BufferedImage image=loaded.image();
                if(image.getWidth()!=config.photoPreset().outputWidthPixels()||image.getHeight()!=config.photoPreset().outputHeightPixels()) {
                    image.flush(); throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,"PHOTO_DIMENSIONS_MISMATCH","Each uploaded photo must match the configured preset pixel dimensions.");
                }
                totalPhotoPixels+=(long)image.getWidth()*image.getHeight();
                if(totalPhotoPixels>MAX_LAYOUT_INPUT_PIXELS) {
                    image.flush(); throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE,"LAYOUT_INPUT_PIXELS_EXCEEDED","The combined decoded photo pixels exceed the layout processing limit.");
                }
                photos.add(image);
            }
            RenderedSheet rendered=renderer.render(layout,photos);
            ByteArrayOutputStream output=new ByteArrayOutputStream();
            OutputStream boundedOutput=new FilterOutputStream(output) {
                private long written;
                @Override public void write(int value) throws IOException { check(1); out.write(value); written++; }
                @Override public void write(byte[] bytes,int offset,int length) throws IOException { check(length); out.write(bytes,offset,length); written+=length; }
                private void check(int length) throws ImageOutputLimitException {
                    if(written+length>MAX_LAYOUT_OUTPUT_BYTES) throw new ImageOutputLimitException();
                }
            };
            if(!ImageIO.write(rendered.fullResolution(),"png",boundedOutput)) throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,"IMAGE_ENCODING_FAILED","The sheet image could not be encoded.");
            rendered.fullResolution().flush(); rendered.preview().flush();
            return new LayoutOutcome(output.toByteArray(),outputWidth,outputHeight);
        } catch(ImageOutputLimitException exception) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE,"LAYOUT_OUTPUT_TOO_LARGE","The encoded sheet exceeds the response size limit.");
        } catch(IOException exception) {
            throw badRequest("INVALID_IMAGE","An uploaded photo could not be read.");
        } finally { photos.forEach(BufferedImage::flush); }
    }

    public byte[] removeBackground(MultipartFile file, BackgroundRemovalRequest request) {
        LoadedImage loaded=load(file);
        try {
            BufferedImage input=loaded.image();
            if(input.getWidth()!=DEFAULT_PRESET.outputWidthPixels()||input.getHeight()!=DEFAULT_PRESET.outputHeightPixels())
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,"PHOTO_DIMENSIONS_MISMATCH","Background removal requires a cropped 413 × 531 photo.");
            Color background;
            try { background=Color.decode(request==null?"#2563EB":request.effectiveColor()); }
            catch (NumberFormatException exception) { throw badRequest("INVALID_BACKGROUND_COLOR","Use a six-digit hex background color."); }
            BufferedImage result=backgroundRemover.remove(input,background);
            try {
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                if(!ImageIO.write(result,"png",bytes)) throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,"IMAGE_ENCODING_FAILED","The processed photo could not be encoded.");
                return bytes.toByteArray();
            } catch(IOException exception) { throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,"IMAGE_ENCODING_FAILED","The processed photo could not be encoded."); }
            finally { result.flush(); }
        } finally { loaded.image().flush(); }
    }

    /** Runs the existing crop, local matting, layout, and PDF engines in order without writing user photos to disk. */
    public AutoProcessOutcome autoProcess(MultipartFile file, AutoProcessRequest request) {
        return autoProcess(file, request, ProcessingProgress.none());
    }

    public AutoProcessOutcome autoProcess(MultipartFile file, AutoProcessRequest request, ProcessingProgress progress) {
        AutoProcessRequest options = request == null ? new AutoProcessRequest(null, null, null, null, null, null, null) : request;
        ProcessingProgress observer = progress == null ? ProcessingProgress.none() : progress;
        PhotoPreset preset = resolvePreset(options.effectivePresetId());
        if (options.effectiveMode() == CropMode.MANUAL && options.manualCrop() == null)
            throw badRequest("MANUAL_CROP_REQUIRED", "Manual crop coordinates are required for MANUAL mode.");
        if (options.effectiveMode() == CropMode.AUTO && options.manualCrop() != null)
            throw badRequest("UNEXPECTED_MANUAL_CROP", "manualCrop is only valid for MANUAL mode.");
        if (options.effectiveMode() == CropMode.MANUAL && options.selectedFaceIndex() != null)
            throw badRequest("UNEXPECTED_FACE_SELECTION", "selectedFaceIndex is only valid for AUTO mode.");
        observer.update(ProcessingStage.VALIDATE_UPLOAD, ProcessingStepState.RUNNING, null);
        observer.update(ProcessingStage.NORMALIZE_ORIENTATION, ProcessingStepState.PENDING, null);
        LoadedImage loaded = load(file, new ImageLoadObserver() {
            @Override public void imageValidated() {
                observer.update(ProcessingStage.VALIDATE_UPLOAD, ProcessingStepState.COMPLETED, null);
                observer.update(ProcessingStage.NORMALIZE_ORIENTATION, ProcessingStepState.RUNNING, null);
            }
            @Override public void orientationNormalized() {
                observer.update(ProcessingStage.NORMALIZE_ORIENTATION, ProcessingStepState.COMPLETED, null);
            }
        });
        byte[] cropJpeg;
        byte[] foregroundPng;
        byte[] composed;
        byte[] sheetPng;
        byte[] pdf;
        int sheetWidth;
        int sheetHeight;
        CropRectangle finalCrop;
        int quantity = options.effectiveQuantity();
        BufferedImage workingImage = loaded.image();
        try {
            FaceDetectionResult detections = null;
            Integer selectedFaceIndex = options.selectedFaceIndex();
            CropResult calculated;
            if (options.effectiveMode() == CropMode.AUTO) {
                observer.update(ProcessingStage.DETECT_FACE, ProcessingStepState.RUNNING, null);
                detections = cropService.detectFaces(loaded);
                observer.update(ProcessingStage.DETECT_FACE, ProcessingStepState.COMPLETED, null);
                boolean canAnalyze = !detections.faces().isEmpty()
                        && detections.status() != FaceDetectionStatus.LOW_CONFIDENCE
                        && (detections.status() != FaceDetectionStatus.MULTIPLE_FACES || selectedFaceIndex != null);
                if (canAnalyze) {
                    observer.update(ProcessingStage.ANALYZE_HEAD_ORIENTATION, ProcessingStepState.RUNNING, null);
                    observer.update(ProcessingStage.STRAIGHTEN_PHOTO, ProcessingStepState.PENDING, null);
                    boolean[] alignmentStarted = {false};
                    FaceStraightener.StraighteningResult straightened = faceStraightener.straighten(
                            workingImage, detections, selectedFaceIndex, event -> {
                                if (event.type() == FaceStraightener.StraighteningEvent.Type.ORIENTATION_ANALYZED) {
                                    boolean invalidLandmarks = event.estimate().status() == RollEstimate.Status.NO_LANDMARKS
                                            || event.estimate().status() == RollEstimate.Status.LOW_LANDMARK_CONFIDENCE
                                            || event.estimate().status() == RollEstimate.Status.LOW_FACE_CONFIDENCE;
                                    String orientationError = event.estimate().status() == RollEstimate.Status.LOW_FACE_CONFIDENCE
                                            ? "LOW_DETECTION_CONFIDENCE" : "LOW_LANDMARK_CONFIDENCE";
                                    observer.update(ProcessingStage.ANALYZE_HEAD_ORIENTATION,
                                            invalidLandmarks ? ProcessingStepState.FAILED : ProcessingStepState.COMPLETED,
                                            invalidLandmarks ? orientationError : null);
                                    if (event.estimate().status() == RollEstimate.Status.WITHIN_TOLERANCE) {
                                        observer.update(ProcessingStage.STRAIGHTEN_PHOTO, ProcessingStepState.SKIPPED, null);
                                    }
                                } else {
                                    alignmentStarted[0] = true;
                                    observer.update(ProcessingStage.STRAIGHTEN_PHOTO, ProcessingStepState.RUNNING, null);
                                }
                            });
                    if (straightened.failureCode() != null) {
                        if (alignmentStarted[0]) {
                            observer.update(ProcessingStage.STRAIGHTEN_PHOTO, ProcessingStepState.FAILED, straightened.failureCode());
                        }
                        return new AutoProcessOutcome(failure(straightened.failureCode(), straightened.failureCode(),
                                warningsFor(straightened.failureCode()), detections.faces()));
                    }
                    if (straightened.rotated()) {
                        workingImage = straightened.image();
                        detections = straightened.detections();
                        selectedFaceIndex = straightened.selectedFaceIndex();
                        observer.update(ProcessingStage.STRAIGHTEN_PHOTO, ProcessingStepState.COMPLETED, null);
                    }
                } else {
                    observer.update(ProcessingStage.ANALYZE_HEAD_ORIENTATION, ProcessingStepState.SKIPPED, null);
                    observer.update(ProcessingStage.STRAIGHTEN_PHOTO, ProcessingStepState.SKIPPED, null);
                }
                observer.update(ProcessingStage.CALCULATE_FRAMING, ProcessingStepState.RUNNING, null);
                calculated = cropService.calculateCrop(workingImage, detections, preset, selectedFaceIndex);
            } else {
                observer.update(ProcessingStage.DETECT_FACE, ProcessingStepState.SKIPPED, null);
                observer.update(ProcessingStage.ANALYZE_HEAD_ORIENTATION, ProcessingStepState.SKIPPED, null);
                observer.update(ProcessingStage.STRAIGHTEN_PHOTO, ProcessingStepState.SKIPPED, null);
                observer.update(ProcessingStage.CALCULATE_FRAMING, ProcessingStepState.RUNNING, null);
                ManualCropRequest coordinates = options.manualCrop();
                calculated = cropService.validateManualCrop(loaded,
                        new CropRectangle(coordinates.x(), coordinates.y(), coordinates.width(), coordinates.height()), preset);
            }
            if (!calculated.successful()) {
                observer.update(ProcessingStage.CALCULATE_FRAMING, ProcessingStepState.FAILED, calculated.status().name());
                String failureCode = validationCode(calculated.status());
                CropFailureResponse failure = failure(failureCode, failureCode,
                        warningCodes(calculated.warnings()), detections == null ? List.of() : detections.faces());
                return new AutoProcessOutcome(null, null, null, null, null, failure);
            }
            observer.update(ProcessingStage.CALCULATE_FRAMING, ProcessingStepState.COMPLETED, null);
            finalCrop = calculated.crop();

            observer.update(ProcessingStage.CROP_PHOTO, ProcessingStepState.RUNNING, null);
            BufferedImage cropImage = cropService.render(workingImage, calculated.crop(), preset);
            try {
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                cropService.writeJpeg(cropImage, output);
                cropJpeg = output.toByteArray();
            } catch (IOException exception) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "IMAGE_ENCODING_FAILED", "The cropped photo could not be encoded.");
            } finally { cropImage.flush(); }
            observer.update(ProcessingStage.CROP_PHOTO, ProcessingStepState.COMPLETED, null);

            observer.update(ProcessingStage.REMOVE_BACKGROUND, ProcessingStepState.RUNNING, null);
            observer.update(ProcessingStage.APPLY_BACKGROUND_COLOR, ProcessingStepState.PENDING, null);
            BufferedImage croppedForMatting;
            try { croppedForMatting = ImageIO.read(new ByteArrayInputStream(cropJpeg)); }
            catch (IOException exception) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "IMAGE_DECODE_FAILED", "The cropped photo could not be decoded for background processing.");
            }
            if (croppedForMatting == null) throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "IMAGE_DECODE_FAILED", "The cropped photo could not be decoded for background processing.");
            BufferedImage foreground;
            try {
                foreground = backgroundRemover.extractForeground(croppedForMatting, step -> {
                    if (step == BackgroundRemovalStep.MASK_READY) {
                        observer.update(ProcessingStage.REMOVE_BACKGROUND, ProcessingStepState.COMPLETED, null);
                        observer.update(ProcessingStage.APPLY_BACKGROUND_COLOR, ProcessingStepState.RUNNING, null);
                    }
                });
            } finally { croppedForMatting.flush(); }
            try {
                foregroundPng = encodePng(foreground, "The transparent foreground could not be encoded.");
                Color background;
                try { background = Color.decode(options.effectiveBackgroundColor()); }
                catch (NumberFormatException exception) { throw badRequest("INVALID_BACKGROUND_COLOR", "Use a six-digit hex background color."); }
                BufferedImage colorized = backgroundRemover.compositeForeground(foreground, background);
                observer.update(ProcessingStage.APPLY_BACKGROUND_COLOR, ProcessingStepState.COMPLETED, null);
                observer.update(ProcessingStage.RENDER_PHOTO, ProcessingStepState.RUNNING, null);
                try {
                    composed = encodePng(colorized, "The processed photo could not be encoded.");
                } finally { colorized.flush(); }
            } finally { foreground.flush(); }
            observer.update(ProcessingStage.RENDER_PHOTO, ProcessingStepState.COMPLETED, null);

            observer.update(ProcessingStage.ARRANGE_A4, ProcessingStepState.RUNNING, null);
            ByteArrayMultipartFile processed = new ByteArrayMultipartFile("photos", "passport-photo.png", "image/png", composed);
            List<MultipartFile> copies = new ArrayList<>(quantity);
            for (int index = 0; index < quantity; index++) copies.add(processed);
            LayoutOutcome sheet = layout(copies, options.layout());
            sheetPng = sheet.png(); sheetWidth = sheet.widthPixels(); sheetHeight = sheet.heightPixels();
            observer.update(ProcessingStage.ARRANGE_A4, ProcessingStepState.COMPLETED, null);

            observer.update(ProcessingStage.PREPARE_PREVIEW, ProcessingStepState.RUNNING, null);
            pdf = createA4Pdf(sheetPng);
            observer.update(ProcessingStage.PREPARE_PREVIEW, ProcessingStepState.COMPLETED, null);
        } finally {
            if (workingImage != loaded.image()) workingImage.flush();
            loaded.image().flush();
        }
        return new AutoProcessOutcome(new AutoProcessManifest("COMPLETED", preset.outputWidthPixels(),
                preset.outputHeightPixels(), sheetWidth, sheetHeight, quantity,
                new com.ocworkdone.passport.api.CropBoundsResponse(finalCrop.x(), finalCrop.y(), finalCrop.width(), finalCrop.height()),
                List.of("Review the generated portrait and background before use.")), cropJpeg, foregroundPng, composed, sheetPng, pdf, null);
    }

    private static byte[] encodePng(BufferedImage image, String message) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            if (!ImageIO.write(image, "png", output)) throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "IMAGE_ENCODING_FAILED", message);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "IMAGE_ENCODING_FAILED", message);
        }
    }

    private static byte[] createA4Pdf(byte[] sheetPng) {
        float widthPoints = 210f * 72f / 25.4f;
        float heightPoints = 297f * 72f / 25.4f;
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(new PDRectangle(widthPoints, heightPoints));
            document.addPage(page);
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(sheetPng));
            if (image == null) throw new IOException("Rendered sheet was not a readable PNG");
            try {
                PDImageXObject pdfImage = LosslessFactory.createFromImage(document, image);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.drawImage(pdfImage, 0, 0, widthPoints, heightPoints);
                }
            } finally { image.flush(); }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "PDF_GENERATION_FAILED", "The A4 PDF could not be generated.");
        }
    }

    private LoadedImage load(MultipartFile file) {
        return load(file, new ImageLoadObserver() { });
    }

    private LoadedImage load(MultipartFile file, ImageLoadObserver observer) {
        if(file==null||file.isEmpty()) throw badRequest("INVALID_IMAGE","A non-empty image file is required.");
        try(InputStream input=file.getInputStream()) { return imageLoader.load(input, observer); }
        catch(ImageValidationException exception) {
            HttpStatus status=switch(exception.code()) {
                case "IMAGE_TOO_LARGE","IMAGE_DIMENSIONS_EXCEEDED" -> HttpStatus.PAYLOAD_TOO_LARGE;
                case "UNSUPPORTED_IMAGE_FORMAT" -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
                default -> HttpStatus.BAD_REQUEST;
            };
            throw new ApiException(status,exception.code(),exception.getMessage());
        } catch(IOException exception) { throw badRequest("INVALID_IMAGE","The image data could not be read."); }
    }

    private static PhotoPreset resolvePreset(String id) {
        if(id==null||id.equals(DEFAULT_PRESET.id())) return DEFAULT_PRESET;
        throw badRequest("UNKNOWN_PRESET","The requested photo preset is not available.");
    }

    private static FaceDetectionResponse detectionResponse(LoadedImage loaded,FaceDetectionResult result) {
        List<String> warnings=switch(result.status()) {
            case NO_FACE -> List.of("MANUAL_ADJUSTMENT_REQUIRED");
            case MULTIPLE_FACES -> List.of("MULTIPLE_FACES_REQUIRE_SELECTION","MANUAL_ADJUSTMENT_REQUIRED");
            case LOW_CONFIDENCE -> List.of("LOW_DETECTION_CONFIDENCE","MANUAL_ADJUSTMENT_REQUIRED");
            case DETECTED -> List.of();
        };
        return new FaceDetectionResponse(result.status().name(),loaded.image().getWidth(),loaded.image().getHeight(),faceDtos(result.faces()),warnings);
    }

    private static List<FaceDetectionDto> faceDtos(List<FaceDetection> faces) {
        return faces.stream().map(face->new FaceDetectionDto(new FaceBoundsDto(face.bounds().x(),face.bounds().y(),face.bounds().width(),face.bounds().height()),
                face.confidence(),face.landmarks().stream().map(point->new FaceLandmarkDto(point.name(),point.x(),point.y())).toList())).toList();
    }
    private static List<String> warningCodes(List<ProcessingWarning> warnings) { return warnings.stream().map(Enum::name).toList(); }
    private static CropFailureResponse failure(String code, String status, List<String> warnings, List<FaceDetection> faces) {
        return new CropFailureResponse(code, failureMessage(code), status, warnings, faceDtos(faces));
    }
    private static List<String> warningsFor(String code) {
        return switch (code) {
            case "EXCESSIVE_HEAD_TILT" -> List.of("EXCESSIVE_HEAD_TILT");
            case "UNSUITABLE_HEAD_POSE" -> List.of("UNSUITABLE_HEAD_POSE");
            case "LOW_LANDMARK_CONFIDENCE" -> List.of("LOW_LANDMARK_CONFIDENCE", "MANUAL_ADJUSTMENT_REQUIRED");
            case "LOW_DETECTION_CONFIDENCE" -> List.of("LOW_DETECTION_CONFIDENCE", "MANUAL_ADJUSTMENT_REQUIRED");
            case "INSUFFICIENT_FRAMING" -> List.of("INSUFFICIENT_FRAMING", "MANUAL_ADJUSTMENT_REQUIRED");
            case "LOW_IMAGE_RESOLUTION" -> List.of("INSUFFICIENT_SOURCE_RESOLUTION", "MANUAL_ADJUSTMENT_REQUIRED");
            case "MULTIPLE_FACES_DETECTED" -> List.of("MULTIPLE_FACES_REQUIRE_SELECTION", "MANUAL_ADJUSTMENT_REQUIRED");
            case "NO_FACE_DETECTED" -> List.of("MANUAL_ADJUSTMENT_REQUIRED");
            default -> List.of("INVALID_CROP_REGION", "MANUAL_ADJUSTMENT_REQUIRED");
        };
    }
    private static String validationCode(CropStatus status) {
        return switch (status) {
            case MULTIPLE_FACES -> "MULTIPLE_FACES_DETECTED";
            case INSUFFICIENT_SOURCE_RESOLUTION -> "LOW_IMAGE_RESOLUTION";
            case FACE_NEAR_IMAGE_BOUNDARY, INSUFFICIENT_FRAMING -> "INSUFFICIENT_FRAMING";
            case LOW_CONFIDENCE -> "LOW_DETECTION_CONFIDENCE";
            default -> status.name();
        };
    }
    private static String failureMessage(CropStatus status) {
        return failureMessage(validationCode(status));
    }
    private static String failureMessage(String code) {
        return switch (code) {
            case "NO_FACE_DETECTED" -> "No face was detected. Upload a clear portrait or adjust the crop manually.";
            case "MULTIPLE_FACES_DETECTED" -> "Several faces were found. Select the intended person or upload a photo with one person.";
            case "LOW_DETECTION_CONFIDENCE" -> "Face detection is uncertain. Upload a clearer, front-facing photo or adjust the crop manually.";
            case "LOW_LANDMARK_CONFIDENCE" -> "The eye landmarks could not be validated reliably. Upload a clear, front-facing photo or adjust the crop manually.";
            case "EXCESSIVE_HEAD_TILT" -> "Your photograph could not be aligned correctly. Please upload a clear, front-facing photograph with your head upright and fully visible.";
            case "UNSUITABLE_HEAD_POSE" -> "Upload a clear, front-facing photograph with your head upright and fully visible.";
            case "INSUFFICIENT_FRAMING" -> "Upload a photograph with more space around your head and shoulders.";
            case "LOW_IMAGE_RESOLUTION" -> "The image resolution is too low for the selected passport photo size. Upload a larger image.";
            case "FACE_TOO_SMALL" -> "The face is too small for reliable framing. Upload a closer portrait with more space around the head and shoulders.";
            case "INVALID_CROP_REGION" -> "The crop coordinates or detected crop region are invalid.";
            case "SUCCESS" -> "The crop completed.";
            default -> "The photograph could not be framed reliably. Choose another photograph or adjust the crop manually.";
        };
    }

    private static LayoutConfig layoutConfig(LayoutRequest request) {
        LayoutConfig defaults=LayoutConfig.defaults();
        LayoutRequest r=request==null?new LayoutRequest(null,null,null,null,null,null,null,null,null,null,null):request;
        int dpi=value(r.dpi(),defaults.dpi());
        BigDecimal photoWidth=value(r.photoWidthMm(),defaults.photoPreset().widthMillimeters());
        BigDecimal photoHeight=value(r.photoHeightMm(),defaults.photoPreset().heightMillimeters());
        PhotoPreset preset=new PhotoPreset("custom",photoWidth.stripTrailingZeros()+"x"+photoHeight.stripTrailingZeros()+"mm",photoWidth,photoHeight,dpi);
        PaperSize paper=new PaperSize("custom-paper","Custom paper",value(r.paperWidthMm(),defaults.paperSize().widthMillimeters()),
                value(r.paperHeightMm(),defaults.paperSize().heightMillimeters()));
        try {
            return new LayoutConfig(paper,preset,dpi,value(r.photosPerRow(),defaults.photosPerRow()),
                    value(r.horizontalSpacingMm(),defaults.horizontalSpacingMm()),value(r.verticalSpacingMm(),defaults.verticalSpacingMm()),
                    value(r.topMarginMm(),defaults.topMarginMm()),value(r.minimumBottomMarginMm(),defaults.minimumBottomMarginMm()),
                    value(r.minimumSideMarginMm(),defaults.minimumSideMarginMm()));
        } catch(LayoutValidationException|IllegalArgumentException exception) {
            String code=exception instanceof LayoutValidationException validation?validation.code():"INVALID_LAYOUT_CONFIGURATION";
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,code,"The requested layout configuration is invalid.");
        }
    }
    private static int value(Integer value,int fallback) { return value==null?fallback:value; }
    private static BigDecimal value(BigDecimal value,BigDecimal fallback) { return value==null?fallback:value; }
    private static ApiException badRequest(String code,String message) { return new ApiException(HttpStatus.BAD_REQUEST,code,message); }

    public record CropOutcome(byte[] jpeg, CropFailureResponse failure) { public boolean successful(){return jpeg!=null;} }
    public record LayoutOutcome(byte[] png,int widthPixels,int heightPixels) { }
    public record AutoProcessOutcome(AutoProcessManifest manifest, byte[] cropJpeg, byte[] foregroundPng,
                                     byte[] photoPng, byte[] sheetPng, byte[] pdf, CropFailureResponse failure) {
        public AutoProcessOutcome(CropFailureResponse failure) { this(null, null, null, null, null, null, failure); }
        public AutoProcessOutcome(AutoProcessManifest manifest, byte[] cropJpeg, byte[] photoPng,
                                  byte[] sheetPng, byte[] pdf) { this(manifest, cropJpeg, null, photoPng, sheetPng, pdf, null); }
        public AutoProcessOutcome(AutoProcessManifest manifest, byte[] cropJpeg, byte[] photoPng,
                                  byte[] sheetPng, byte[] pdf, CropFailureResponse failure) {
            this(manifest, cropJpeg, null, photoPng, sheetPng, pdf, failure);
        }
        public boolean successful() { return failure == null; }
    }
    private record ByteArrayMultipartFile(String name, String originalFilename, String contentType, byte[] bytes) implements MultipartFile {
        @Override public String getName() { return name; }
        @Override public String getOriginalFilename() { return originalFilename; }
        @Override public String getContentType() { return contentType; }
        @Override public boolean isEmpty() { return bytes.length == 0; }
        @Override public long getSize() { return bytes.length; }
        @Override public byte[] getBytes() { return bytes.clone(); }
        @Override public InputStream getInputStream() { return new ByteArrayInputStream(bytes); }
        @Override public void transferTo(File destination) throws IOException { java.nio.file.Files.write(destination.toPath(), bytes); }
    }
    private static final class ImageOutputLimitException extends IOException { }
}
