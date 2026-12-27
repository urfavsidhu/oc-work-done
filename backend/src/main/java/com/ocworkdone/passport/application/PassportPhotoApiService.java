package com.ocworkdone.passport.application;

import com.ocworkdone.passport.api.*;
import com.ocworkdone.passport.domain.*;
import com.ocworkdone.passport.face.*;
import com.ocworkdone.passport.image.*;
import com.ocworkdone.passport.layout.*;
import com.ocworkdone.passport.background.BackgroundRemover;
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

    public PassportPhotoApiService(ImageLoader imageLoader, PhotoCropService cropService,
                                   A4LayoutCalculator layoutCalculator, A4Renderer renderer, BackgroundRemover backgroundRemover) {
        this.imageLoader=imageLoader; this.cropService=cropService; this.layoutCalculator=layoutCalculator; this.renderer=renderer;
        this.backgroundRemover=backgroundRemover;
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
        try {
            FaceDetectionResult detections=null;
            CropResult result;
            if (request.mode()==CropMode.MANUAL) {
                ManualCropRequest coordinates=request.manualCrop();
                CropRectangle crop=new CropRectangle(coordinates.x(),coordinates.y(),coordinates.width(),coordinates.height());
                result=cropService.validateManualCrop(loaded,crop,preset);
            } else {
                detections=cropService.detectFaces(loaded);
                result=cropService.calculateCrop(loaded,detections,preset,request.selectedFaceIndex());
            }
            if (!result.successful()) return new CropOutcome(null,new CropFailureResponse(result.status().name(),failureMessage(result.status()),
                    result.status().name(),warningCodes(result.warnings()),detections==null?List.of():faceDtos(detections.faces())));
            BufferedImage output=cropService.render(loaded.image(),result.crop(),preset);
            try {
                ByteArrayOutputStream bytes=new ByteArrayOutputStream(); cropService.writeJpeg(output,bytes);
                return new CropOutcome(bytes.toByteArray(),null);
            } catch(IOException exception) { throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,"IMAGE_ENCODING_FAILED","The cropped image could not be encoded."); }
            finally { output.flush(); }
        } finally { loaded.image().flush(); }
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
        AutoProcessRequest options = request == null ? new AutoProcessRequest(null, null, null, null) : request;
        CropOutcome crop = crop(file, new PassportCropRequest(CropMode.AUTO, DEFAULT_PRESET.id(), options.selectedFaceIndex(), null));
        if (!crop.successful()) return new AutoProcessOutcome(null, null, null, null, null, crop.failure());
        ByteArrayMultipartFile cropped = new ByteArrayMultipartFile("file", "passport-photo.jpg", "image/jpeg", crop.jpeg());
        byte[] composed = removeBackground(cropped, new BackgroundRemovalRequest(options.effectiveBackgroundColor()));
        ByteArrayMultipartFile processed = new ByteArrayMultipartFile("photos", "passport-photo.png", "image/png", composed);
        int quantity = options.effectiveQuantity();
        List<MultipartFile> copies = new ArrayList<>(quantity);
        for (int index = 0; index < quantity; index++) copies.add(processed);
        LayoutOutcome sheet = layout(copies, options.layout());
        byte[] pdf = createA4Pdf(sheet.png());
        return new AutoProcessOutcome(new AutoProcessManifest("COMPLETED", DEFAULT_PRESET.outputWidthPixels(),
                DEFAULT_PRESET.outputHeightPixels(), sheet.widthPixels(), sheet.heightPixels(), quantity,
                List.of("Review the generated portrait and background before use.")),
                crop.jpeg(), composed, sheet.png(), pdf, null);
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
        if(file==null||file.isEmpty()) throw badRequest("INVALID_IMAGE","A non-empty image file is required.");
        try(InputStream input=file.getInputStream()) { return imageLoader.load(input); }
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
    private static String failureMessage(CropStatus status) {
        return switch(status) {
            case NO_FACE_DETECTED -> "No face was detected; provide a manual crop.";
            case MULTIPLE_FACES -> "Select the intended face or provide a manual crop.";
            case LOW_CONFIDENCE -> "Face detection confidence is too low; provide a manual crop.";
            case FACE_TOO_SMALL -> "The detected face is too small for a reliable automatic crop.";
            case INSUFFICIENT_SOURCE_RESOLUTION -> "The image does not contain enough source pixels for this preset.";
            case FACE_NEAR_IMAGE_BOUNDARY -> "The face is too close to an image boundary for the requested framing.";
            case INVALID_CROP_REGION -> "The crop coordinates or detected crop region are invalid.";
            case SUCCESS -> "The crop completed.";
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
    public record AutoProcessOutcome(AutoProcessManifest manifest, byte[] cropJpeg, byte[] photoPng,
                                     byte[] sheetPng, byte[] pdf, CropFailureResponse failure) {
        public AutoProcessOutcome(CropFailureResponse failure) { this(null, null, null, null, null, failure); }
        public AutoProcessOutcome(AutoProcessManifest manifest, byte[] cropJpeg, byte[] photoPng,
                                  byte[] sheetPng, byte[] pdf) { this(manifest, cropJpeg, photoPng, sheetPng, pdf, null); }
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
