package com.ocworkdone.passport.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ocworkdone.application.OcWorkDoneApplication;
import com.ocworkdone.passport.domain.CropRectangle;
import com.ocworkdone.passport.background.BackgroundRemover;
import com.ocworkdone.passport.face.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import java.util.List;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=OcWorkDoneApplication.class)
@AutoConfigureMockMvc
class PassportPhotoApiIntegrationTest {
    private static final String ORIGIN="http://localhost:5173";
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockitoBean FaceDetector faceDetector;
    @MockitoBean BackgroundRemover backgroundRemover;

    @BeforeEach void detectedPortraitByDefault() { when(faceDetector.detect(any())).thenReturn(detectedFace()); }

    @Test void presetsExposeDefaultPhotoContract() throws Exception {
        mockMvc.perform(get("/api/v1/passport/presets").header("Origin",ORIGIN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.presets[0].id",is("35x45mm")))
                .andExpect(jsonPath("$.presets[0].outputWidthPixels",is(413)))
                .andExpect(jsonPath("$.presets[0].outputHeightPixels",is(531)));
    }

    @Test void detectReturnsMappedFacesAndMultipleFaceWarning() throws Exception {
        when(faceDetector.detect(any())).thenReturn(new FaceDetectionResult(FaceDetectionStatus.MULTIPLE_FACES,
                List.of(face(300,350),face(720,360))));
        mockMvc.perform(multipart("/api/v1/passport/detect").file(pngPart("file",1200,1600)).header("Origin",ORIGIN))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status",is("MULTIPLE_FACES")))
                .andExpect(jsonPath("$.sourceWidth",is(1200))).andExpect(jsonPath("$.detections.length()",is(2)))
                .andExpect(jsonPath("$.detections[0].bounds.x",is(300)))
                .andExpect(jsonPath("$.warnings[0]",is("MULTIPLE_FACES_REQUIRE_SELECTION")));
    }

    @Test void noFaceAndLowConfidenceResponsesIncludeManualWarnings() throws Exception {
        when(faceDetector.detect(any())).thenReturn(new FaceDetectionResult(FaceDetectionStatus.NO_FACE,List.of()));
        mockMvc.perform(multipart("/api/v1/passport/detect").file(pngPart("file",800,1000)).header("Origin",ORIGIN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status",is("NO_FACE")))
                .andExpect(jsonPath("$.warnings[0]",is("MANUAL_ADJUSTMENT_REQUIRED")));
        when(faceDetector.detect(any())).thenReturn(new FaceDetectionResult(FaceDetectionStatus.LOW_CONFIDENCE,List.of(face(300,300,.4))));
        mockMvc.perform(multipart("/api/v1/passport/detect").file(pngPart("file",800,1000)).header("Origin",ORIGIN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status",is("LOW_CONFIDENCE")))
                .andExpect(jsonPath("$.warnings[0]",is("LOW_DETECTION_CONFIDENCE")));
    }

    @Test void automaticCropReturnsJpegAtPresetDimensions() throws Exception {
        mockMvc.perform(multipart("/api/v1/passport/crop").file(pngPart("file",1200,1600))
                        .file(jsonPart("request","{\"mode\":\"AUTO\"}")).header("Origin",ORIGIN))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_JPEG))
                .andExpect(header().string("X-Photo-Width-Px","413")).andExpect(header().string("X-Photo-Height-Px","531"));
    }

    @Test void manualCropWorksWithoutCallingDetector() throws Exception {
        mockMvc.perform(multipart("/api/v1/passport/crop").file(pngPart("file",1200,1600))
                        .file(jsonPart("request","{\"mode\":\"MANUAL\",\"manualCrop\":{\"x\":250,\"y\":200,\"width\":700,\"height\":900}}"))
                        .header("Origin",ORIGIN))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_JPEG));
        verifyNoInteractions(faceDetector);
    }

    @Test void cropRequiresExplicitSelectionForMultipleFaces() throws Exception {
        when(faceDetector.detect(any())).thenReturn(new FaceDetectionResult(FaceDetectionStatus.MULTIPLE_FACES,List.of(face(300,350),face(720,350))));
        mockMvc.perform(multipart("/api/v1/passport/crop").file(pngPart("file",1200,1600))
                        .file(jsonPart("request","{\"mode\":\"AUTO\"}")).header("Origin",ORIGIN))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.status",is("MULTIPLE_FACES")))
                .andExpect(jsonPath("$.warnings[0]",is("MULTIPLE_FACES_REQUIRE_SELECTION")))
                .andExpect(jsonPath("$.detections.length()",is(2)));
        mockMvc.perform(multipart("/api/v1/passport/crop").file(pngPart("file",1200,1600))
                        .file(jsonPart("request","{\"mode\":\"AUTO\",\"selectedFaceIndex\":1}")).header("Origin",ORIGIN))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_JPEG));
    }

    @Test void unsupportedImageInvalidCoordinatesAndDetectorUnavailableHaveStableErrors() throws Exception {
        var unsupported=new MockMultipartFile("file","x.bin","application/octet-stream","plain text".getBytes());
        mockMvc.perform(multipart("/api/v1/passport/detect").file(unsupported).header("Origin",ORIGIN))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.code",is("UNSUPPORTED_IMAGE_FORMAT")));
        mockMvc.perform(multipart("/api/v1/passport/crop").file(pngPart("file",1200,1600))
                        .file(jsonPart("request","{\"mode\":\"MANUAL\",\"manualCrop\":{\"x\":900,\"y\":0,\"width\":700,\"height\":900}}"))
                        .header("Origin",ORIGIN))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.status",is("INVALID_CROP_REGION")));
        var corrupt=new MockMultipartFile("file","corrupt.jpg","image/jpeg",new byte[]{(byte)0xff,(byte)0xd8,(byte)0xff});
        mockMvc.perform(multipart("/api/v1/passport/detect").file(corrupt).header("Origin",ORIGIN))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code",is("CORRUPTED_IMAGE")));
        mockMvc.perform(multipart("/api/v1/passport/crop").file(pngPart("file",1200,1600))
                        .file(jsonPart("request","{\"mode\":\"MANUAL\",\"manualCrop\":{\"x\":-1,\"y\":0,\"width\":700,\"height\":900}}"))
                        .header("Origin",ORIGIN))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code",is("VALIDATION_FAILED")))
                .andExpect(jsonPath("$.errors[0].field",is("manualCrop.x")));
    }

    @Test void layoutReturnsPngSheetAndRejectsOverflow() throws Exception {
        MockMultipartFile tile=pngPart("photos",413,531);
        var response=mockMvc.perform(multipart("/api/v1/passport/layout").file(tile).header("Origin",ORIGIN))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG))
                .andExpect(header().string("X-Sheet-Width-Px","2480")).andExpect(header().string("X-Sheet-Height-Px","3508")).andReturn();
        BufferedImage decoded=ImageIO.read(new ByteArrayInputStream(response.getResponse().getContentAsByteArray()));
        assertEquals(2480,decoded.getWidth()); assertEquals(3508,decoded.getHeight());
        var request=jsonPart("request","{\"photosPerRow\":5}");
        var builder= multipart("/api/v1/passport/layout").file(request);
        builder.header("Origin",ORIGIN);
        for(int i=0;i<26;i++) builder.file(pngPart("photos",413,531));
        mockMvc.perform(builder).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code",is("PHOTO_CAPACITY_EXCEEDED")));
        mockMvc.perform(multipart("/api/v1/passport/layout").file(tile)
                        .file(jsonPart("request","{\"photosPerRow\":6}" )).header("Origin",ORIGIN))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code",is("ROW_DOES_NOT_FIT")));
    }

    @Test void backgroundEndpointReturnsNoStorePngAndUsesSelectedColor() throws Exception {
        when(backgroundRemover.remove(any(),any())).thenAnswer(invocation -> {
            Color color=invocation.getArgument(1);
            BufferedImage output=new BufferedImage(413,531,BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics=output.createGraphics();
            try { graphics.setColor(color); graphics.fillRect(0,0,413,531); }
            finally { graphics.dispose(); }
            return output;
        });
        mockMvc.perform(multipart("/api/v1/passport/background").file(pngPart("file",413,531))
                        .file(jsonPart("request","{\"backgroundColor\":\"#123ABC\"}")).header("Origin",ORIGIN))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG))
                .andExpect(header().string("Cache-Control",org.hamcrest.Matchers.containsString("no-store")));
        verify(backgroundRemover).remove(any(),eq(new Color(0x12,0x3A,0xBC)));
    }

    @Test void oneClickReturnsPhotoSheetAndA4PdfWithoutBase64() throws Exception {
        when(backgroundRemover.remove(any(),any(),any())).thenAnswer(invocation -> {
            BufferedImage output = new BufferedImage(413, 531, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = output.createGraphics();
            try { graphics.setColor(invocation.getArgument(1)); graphics.fillRect(0, 0, 413, 531); }
            finally { graphics.dispose(); }
            @SuppressWarnings("unchecked") java.util.function.Consumer<com.ocworkdone.passport.background.BackgroundRemovalStep> observer = invocation.getArgument(2);
            observer.accept(com.ocworkdone.passport.background.BackgroundRemovalStep.MASK_READY);
            observer.accept(com.ocworkdone.passport.background.BackgroundRemovalStep.COMPOSITE_READY);
            return output;
        });
        var response = mockMvc.perform(multipart("/api/v1/passport/auto-process")
                        .file(pngPart("file", 1200, 1600))
                        .file(jsonPart("request", "{\"quantity\":1,\"backgroundColor\":\"#2563EB\"}"))
                        .header("Origin", ORIGIN))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andReturn();
        byte[] body = response.getResponse().getContentAsByteArray();
        String boundary = response.getResponse().getContentType().split("boundary=")[1];
        String asText = new String(body, java.nio.charset.StandardCharsets.ISO_8859_1);
        assertTrue(asText.contains("name=\"manifest\""));
        assertTrue(asText.contains("name=\"crop\""));
        assertTrue(asText.contains("name=\"photo\""));
        assertTrue(asText.contains("name=\"sheet\""));
        assertTrue(asText.contains("name=\"pdf\""));
        assertTrue(asText.contains("%PDF-"));
        assertTrue(asText.contains("\"quantity\":1"));
        assertTrue(asText.contains("--" + boundary + "--"));
        String pdfHeader = "name=\"pdf\"; filename=\"passport-sheet.pdf\"\r\nContent-Type: application/pdf\r\n\r\n";
        int pdfStart = asText.indexOf(pdfHeader) + pdfHeader.length();
        int pdfEnd = asText.indexOf("\r\n--" + boundary + "--", pdfStart);
        byte[] pdfBytes = java.util.Arrays.copyOfRange(body, pdfStart, pdfEnd);
        try (var document = org.apache.pdfbox.Loader.loadPDF(pdfBytes)) {
            assertEquals(1, document.getNumberOfPages());
            assertEquals(210f * 72f / 25.4f, document.getPage(0).getMediaBox().getWidth(), 0.05f);
            assertEquals(297f * 72f / 25.4f, document.getPage(0).getMediaBox().getHeight(), 0.05f);
        }
        verify(backgroundRemover).remove(any(), eq(new Color(0x25, 0x63, 0xEB)), any());
    }

    @Test void oneClickJobReturnsRealStageUpdatesAndSeparateFinalAssets() throws Exception {
        when(backgroundRemover.remove(any(), any(), any())).thenAnswer(invocation -> {
            BufferedImage output = new BufferedImage(413, 531, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = output.createGraphics();
            try { graphics.setColor(invocation.getArgument(1)); graphics.fillRect(0, 0, 413, 531); }
            finally { graphics.dispose(); }
            @SuppressWarnings("unchecked") java.util.function.Consumer<com.ocworkdone.passport.background.BackgroundRemovalStep> observer = invocation.getArgument(2);
            observer.accept(com.ocworkdone.passport.background.BackgroundRemovalStep.MASK_READY);
            observer.accept(com.ocworkdone.passport.background.BackgroundRemovalStep.COMPOSITE_READY);
            return output;
        });
        String acceptedJson = mockMvc.perform(multipart("/api/v1/passport/auto-process/jobs")
                        .file(pngPart("file", 1200, 1600))
                        .file(jsonPart("request", "{\"quantity\":1,\"presetId\":\"35x45mm\"}")))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andReturn().getResponse().getContentAsString();
        String jobId = new ObjectMapper().readTree(acceptedJson).get("jobId").asText();
        String statusJson = "";
        for (int attempt = 0; attempt < 500; attempt++) {
            statusJson = mockMvc.perform(get("/api/v1/passport/auto-process/jobs/" + jobId))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            if (new ObjectMapper().readTree(statusJson).get("status").asText().equals("COMPLETED")) break;
            Thread.sleep(10);
        }
        assertEquals("COMPLETED", new ObjectMapper().readTree(statusJson).get("status").asText());
        assertEquals(10, new ObjectMapper().readTree(statusJson).get("steps").size());
        assertTrue(statusJson.contains("\"status\":\"COMPLETED\""));
        mockMvc.perform(get("/api/v1/passport/auto-process/jobs/" + jobId + "/result"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"pdf\"")));
    }

    @Test void manualCropJobSkipsDetectionAndContinuesThroughBackgroundAndA4() throws Exception {
        when(backgroundRemover.remove(any(), any(), any())).thenAnswer(invocation -> {
            BufferedImage output = new BufferedImage(413, 531, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = output.createGraphics();
            try { graphics.setColor(invocation.getArgument(1)); graphics.fillRect(0, 0, 413, 531); }
            finally { graphics.dispose(); }
            @SuppressWarnings("unchecked") java.util.function.Consumer<com.ocworkdone.passport.background.BackgroundRemovalStep> observer = invocation.getArgument(2);
            observer.accept(com.ocworkdone.passport.background.BackgroundRemovalStep.MASK_READY);
            observer.accept(com.ocworkdone.passport.background.BackgroundRemovalStep.COMPOSITE_READY);
            return output;
        });
        String accepted = mockMvc.perform(multipart("/api/v1/passport/auto-process/jobs")
                        .file(pngPart("file", 1200, 1600))
                        .file(jsonPart("request", "{\"mode\":\"MANUAL\",\"manualCrop\":{\"x\":250,\"y\":100,\"width\":700,\"height\":900},\"quantity\":1}")))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String jobId = new ObjectMapper().readTree(accepted).get("jobId").asText();
        String statusJson = "";
        for (int attempt = 0; attempt < 500; attempt++) {
            statusJson = mockMvc.perform(get("/api/v1/passport/auto-process/jobs/" + jobId))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            if (List.of("COMPLETED", "FAILED").contains(new ObjectMapper().readTree(statusJson).get("status").asText())) break;
            Thread.sleep(10);
        }
        var status = new ObjectMapper().readTree(statusJson);
        assertEquals("COMPLETED", status.get("status").asText());
        assertEquals("SKIPPED", status.get("steps").get(2).get("status").asText());
        assertEquals("COMPLETED", status.get("steps").get(4).get("status").asText());
        assertEquals("COMPLETED", status.get("steps").get(8).get("status").asText());
        mockMvc.perform(get("/api/v1/passport/auto-process/jobs/" + jobId + "/result"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "\"cropBounds\":{\"x\":250,\"y\":100,\"width\":700,\"height\":900}")));
        verify(faceDetector, never()).detect(any());
    }

    @Test void originHostAndCrossSiteFetchAreRejected() throws Exception {
        mockMvc.perform(get("/api/health").header("Origin","https://evil.example"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code",is("ORIGIN_NOT_ALLOWED")));
        mockMvc.perform(get("/api/health").header("Host","example.com"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code",is("HOST_NOT_ALLOWED")));
        mockMvc.perform(get("/api/health").header("Sec-Fetch-Site","cross-site"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code",is("CROSS_SITE_REQUEST")));
    }

    @Test void excessiveImageBytesReturn413() throws Exception {
        byte[] oversized=new byte[20*1024*1024+1];
        var part=new MockMultipartFile("file","ignored.jpg","image/jpeg",oversized);
        mockMvc.perform(multipart("/api/v1/passport/detect").file(part).header("Origin",ORIGIN))
                .andExpect(status().isPayloadTooLarge()).andExpect(jsonPath("$.code",is("IMAGE_TOO_LARGE")));
    }

    private MockMultipartFile pngPart(String name,int width,int height) throws Exception {
        BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics=image.createGraphics();
        try { graphics.setColor(new Color(235,222,206)); graphics.fillRect(0,0,width,height); graphics.setColor(Color.BLUE); graphics.fillOval(width/3,height/5,width/3,height/3); }
        finally { graphics.dispose(); }
        ByteArrayOutputStream bytes=new ByteArrayOutputStream(); ImageIO.write(image,"png",bytes);
        return new MockMultipartFile(name,"local-synthetic.png","application/octet-stream",bytes.toByteArray());
    }
    private MockMultipartFile jsonPart(String name,String json) { return new MockMultipartFile(name,"","application/json",json.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
    private FaceDetectionResult detectedFace() { return new FaceDetectionResult(FaceDetectionStatus.DETECTED,List.of(face(400,400))); }
    private FaceDetection face(int x,int y) { return face(x,y,.98); }
    private FaceDetection face(int x,int y,double confidence) {
        return new FaceDetection(new CropRectangle(x,y,300,420),confidence,List.of(new FaceLandmark("noseTip",x+150,y+220)));
    }
}
