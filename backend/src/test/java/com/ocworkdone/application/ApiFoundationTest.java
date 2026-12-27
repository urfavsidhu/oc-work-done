package com.ocworkdone.application;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "oc-work-done.face.model-path=target/test-missing-yunet.onnx",
        "oc-work-done.background.model-path=target/test-missing-modnet.onnx"
})
@AutoConfigureMockMvc
class ApiFoundationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointReportsOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ok")));
    }

    @Test
    void toolsEndpointReportsPassportPhotoAsComingSoon() throws Exception {
        mockMvc.perform(get("/api/tools"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tools[0].id", is("passport-photo-maker")))
                .andExpect(jsonPath("$.tools[0].availability", is("COMING_SOON")))
                .andExpect(jsonPath("$.tools[0].route", is("/passport-photo")));
    }

    @Test
    void unknownApiPathUsesStandardizedErrorResponse() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("NOT_FOUND")))
                .andExpect(jsonPath("$.timestamp", notNullValue()))
                .andExpect(jsonPath("$.path", is("/api/does-not-exist")));
    }

    @Test
    void unsupportedMethodUsesStandardizedErrorResponse() throws Exception {
        mockMvc.perform(post("/api/health"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code", is("METHOD_NOT_ALLOWED")))
                .andExpect(jsonPath("$.status", is(405)))
                .andExpect(jsonPath("$.path", is("/api/health")));
    }

    @Test
    void developmentCorsAllowsOnlyConfiguredFrontendOrigin() throws Exception {
        mockMvc.perform(get("/api/health").header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        mockMvc.perform(get("/api/health").header("Origin", "http://localhost:5174"))
                .andExpect(status().isForbidden())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
