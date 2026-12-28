package com.ocworkdone.config;

import com.ocworkdone.application.OcWorkDoneApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = OcWorkDoneApplication.class, properties = {
        "spring.profiles.active=cloud",
        "oc-work-done.security.allowed-hosts=ocwd-test.onrender.com",
        "oc-work-done.security.allowed-origins=https://ocworkdone.vercel.app",
        "oc-work-done.cors.allowed-origins=https://ocworkdone.vercel.app"
})
@AutoConfigureMockMvc
class CloudApiSecurityIntegrationTest {
    @Autowired MockMvc mockMvc;

    @Test void healthAllowsConfiguredFrontendAcrossRenderProxyHost() throws Exception {
        mockMvc.perform(get("/api/health").header("Host", "ocwd-test.onrender.com")
                        .header("Origin", "https://ocworkdone.vercel.app").header("Sec-Fetch-Site", "cross-site"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://ocworkdone.vercel.app"))
                .andExpect(jsonPath("$.status", is("ok")));
    }

    @Test void cloudPreflightAllowsOnlyConfiguredOriginAndHeaders() throws Exception {
        mockMvc.perform(options("/api/v1/passport/auto-process")
                        .header("Host", "ocwd-test.onrender.com")
                        .header("Origin", "https://ocworkdone.vercel.app")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://ocworkdone.vercel.app"))
                .andExpect(header().string("Access-Control-Allow-Methods", org.hamcrest.Matchers.containsString("POST")))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    @Test void cloudRejectsUnconfiguredOriginsAndHosts() throws Exception {
        mockMvc.perform(get("/api/health").header("Host", "ocwd-test.onrender.com")
                        .header("Origin", "https://evil.example"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code", is("ORIGIN_NOT_ALLOWED")));
        mockMvc.perform(get("/api/health").header("Host", "evil.example")
                        .header("Origin", "https://ocworkdone.vercel.app"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code", is("HOST_NOT_ALLOWED")));
    }

    @Test void cloudAllowsJobCancellationPreflightForConfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/passport/auto-process/jobs/test-job")
                        .header("Host", "ocwd-test.onrender.com")
                        .header("Origin", "https://ocworkdone.vercel.app")
                        .header("Access-Control-Request-Method", "DELETE"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://ocworkdone.vercel.app"))
                .andExpect(header().string("Access-Control-Allow-Methods", org.hamcrest.Matchers.containsString("DELETE")));
    }
}
