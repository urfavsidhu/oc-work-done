package com.ocworkdone.passport.api;

import com.ocworkdone.application.OcWorkDoneApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=OcWorkDoneApplication.class, properties = "oc-work-done.face.model-path=target/missing-yunet-test-model.onnx")
@AutoConfigureMockMvc
class FaceDetectorUnavailableIntegrationTest {
    @Autowired MockMvc mockMvc;

    @Test void automaticDetectionReportsModelUnavailableWhenNoLocalDetectorIsConfigured() throws Exception {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(100,100,BufferedImage.TYPE_INT_RGB),"png",bytes);
        var image=new MockMultipartFile("file","synthetic.png","image/png",bytes.toByteArray());
        mockMvc.perform(multipart("/api/v1/passport/detect").file(image).header("Origin","http://localhost:5173"))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code",is("MODEL_UNAVAILABLE")));
    }
}
