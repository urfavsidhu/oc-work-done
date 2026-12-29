package com.ocworkdone.passport.api;

import com.ocworkdone.passport.application.PassportPhotoApiService;
import com.ocworkdone.passport.application.AutoProcessJobService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/api/v1/passport")
public class PassportPhotoController {
    private final PassportPhotoApiService service;
    private final AutoProcessJobService jobs;
    public PassportPhotoController(PassportPhotoApiService service, AutoProcessJobService jobs) { this.service=service; this.jobs=jobs; }

    @GetMapping("/presets")
    public PresetListResponse presets() { return service.presets(); }

    @PostMapping(value="/detect",consumes=MediaType.MULTIPART_FORM_DATA_VALUE,produces=MediaType.APPLICATION_JSON_VALUE)
    public FaceDetectionResponse detect(@RequestPart("file") MultipartFile file) { return service.detect(file); }

    @PostMapping(value="/crop",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> crop(@RequestPart("file") MultipartFile file,
                                  @Valid @RequestPart("request") PassportCropRequest request) {
        PassportPhotoApiService.CropOutcome outcome=service.crop(file,request);
        if(!outcome.successful()) return ResponseEntity.unprocessableEntity().contentType(MediaType.APPLICATION_JSON).body(outcome.failure());
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.noStore())
                .header("X-Processing-Mode",request.mode().name())
                .header("X-Photo-Width-Px","413").header("X-Photo-Height-Px","531").body(outcome.jpeg());
    }

    @PostMapping(value="/background", consumes=MediaType.MULTIPART_FORM_DATA_VALUE, produces=MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> removeBackground(@RequestPart("file") MultipartFile file,
            @Valid @RequestPart(name="request", required=false) BackgroundRemovalRequest request) {
        byte[] png=service.removeBackground(file,request);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noStore()).body(png);
    }

    @PostMapping(value="/layout",consumes=MediaType.MULTIPART_FORM_DATA_VALUE,produces="image/png")
    public ResponseEntity<byte[]> layout(@RequestPart("photos") List<MultipartFile> photos,
                                         @Valid @RequestPart(name="request",required=false) LayoutRequest request) {
        PassportPhotoApiService.LayoutOutcome outcome=service.layout(photos,request);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noStore())
                .header("X-Sheet-Width-Px",Integer.toString(outcome.widthPixels()))
                .header("X-Sheet-Height-Px",Integer.toString(outcome.heightPixels())).body(outcome.png());
    }

    @PostMapping(value="/auto-process", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> autoProcess(@RequestPart("file") MultipartFile file,
            @Valid @RequestPart(name="request", required=false) AutoProcessRequest request) {
        PassportPhotoApiService.AutoProcessOutcome outcome = service.autoProcess(file, request);
        if (!outcome.successful()) return ResponseEntity.unprocessableEntity().contentType(MediaType.APPLICATION_JSON)
                .cacheControl(CacheControl.noStore()).body(outcome.failure());
        return autoProcessMultipart(outcome);
    }

    @PostMapping(value="/auto-process/jobs", consumes=MediaType.MULTIPART_FORM_DATA_VALUE,
            produces=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AutoProcessJobAcceptedResponse> startAutoProcess(@RequestPart("file") MultipartFile file,
            @Valid @RequestPart(name="request", required=false) AutoProcessRequest request) {
        return ResponseEntity.accepted().cacheControl(CacheControl.noStore()).body(jobs.start(file, request));
    }

    @GetMapping(value="/auto-process/jobs/{jobId}", produces=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AutoProcessJobStatusResponse> autoProcessStatus(@PathVariable String jobId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(jobs.status(jobId));
    }

    @GetMapping(value="/auto-process/jobs/{jobId}/result")
    public ResponseEntity<?> autoProcessResult(@PathVariable String jobId) {
        return autoProcessMultipart(jobs.result(jobId));
    }

    @DeleteMapping(value="/auto-process/jobs/{jobId}")
    public ResponseEntity<Void> cancelAutoProcess(@PathVariable String jobId) {
        jobs.cancel(jobId);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    private static ResponseEntity<?> autoProcessMultipart(PassportPhotoApiService.AutoProcessOutcome outcome) {
        String boundary = "ocwd-" + UUID.randomUUID().toString().replace("-", "");
        try {
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            writeField(body, boundary, "manifest", manifestJson(outcome.manifest()));
            writeFile(body, boundary, "crop", "passport-crop.jpg", "image/jpeg", outcome.cropJpeg());
            writeFile(body, boundary, "foreground", "passport-foreground.png", "image/png", outcome.foregroundPng());
            writeFile(body, boundary, "photo", "passport-photo.png", "image/png", outcome.photoPng());
            writeFile(body, boundary, "sheet", "passport-sheet.png", "image/png", outcome.sheetPng());
            writeFile(body, boundary, "pdf", "passport-sheet.pdf", "application/pdf", outcome.pdf());
            body.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.US_ASCII));
            return ResponseEntity.ok().contentType(MediaType.parseMediaType("multipart/form-data; boundary=" + boundary))
                    .cacheControl(CacheControl.noStore()).body(body.toByteArray());
        } catch (IOException impossible) {
            throw new IllegalStateException("In-memory multipart response could not be assembled", impossible);
        }
    }

    private static String manifestJson(AutoProcessManifest m) {
        return "{\"status\":\"" + m.status() + "\",\"photoWidthPixels\":" + m.photoWidthPixels()
                + ",\"photoHeightPixels\":" + m.photoHeightPixels() + ",\"sheetWidthPixels\":" + m.sheetWidthPixels()
                + ",\"sheetHeightPixels\":" + m.sheetHeightPixels() + ",\"quantity\":" + m.quantity()
                + ",\"cropBounds\":" + cropBoundsJson(m.cropBounds())
                + ",\"warnings\":[\"Review the generated portrait and background before use.\"]}";
    }
    private static String cropBoundsJson(CropBoundsResponse bounds) {
        if (bounds == null) return "null";
        return "{\"x\":" + bounds.x() + ",\"y\":" + bounds.y() + ",\"width\":" + bounds.width()
                + ",\"height\":" + bounds.height() + "}";
    }
    private static void writeField(ByteArrayOutputStream out, String boundary, String name, String value) throws IOException {
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n")
                .getBytes(StandardCharsets.US_ASCII));
        out.write(value.getBytes(StandardCharsets.UTF_8)); out.write("\r\n".getBytes(StandardCharsets.US_ASCII));
    }
    private static void writeFile(ByteArrayOutputStream out, String boundary, String name, String filename,
                                  String contentType, byte[] data) throws IOException {
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"; filename=\"" + filename
                + "\"\r\nContent-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(data); out.write("\r\n".getBytes(StandardCharsets.US_ASCII));
    }
}
