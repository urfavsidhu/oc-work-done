package com.ocworkdone.passport.api;

import com.ocworkdone.passport.application.PassportPhotoApiService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
@RequestMapping("/api/v1/passport")
public class PassportPhotoController {
    private final PassportPhotoApiService service;
    public PassportPhotoController(PassportPhotoApiService service) { this.service=service; }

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
}
