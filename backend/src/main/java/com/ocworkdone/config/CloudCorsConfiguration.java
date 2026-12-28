package com.ocworkdone.config;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@Profile("cloud")
public class CloudCorsConfiguration {
    @Bean
    WebMvcConfigurer cloudCorsConfigurer(@Value("${oc-work-done.cors.allowed-origins}") String origins) {
        String[] allowedOrigins = Arrays.stream(origins.split(","))
                .map(String::trim).filter(value -> !value.isEmpty()).toArray(String[]::new);
        return new WebMvcConfigurer() {
            @Override public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins(allowedOrigins)
                        .allowedMethods("GET", "POST", "DELETE", "OPTIONS")
                        .allowedHeaders("Accept", "Content-Type")
                        .exposedHeaders("X-Processing-Mode", "X-Photo-Width-Px", "X-Photo-Height-Px",
                                "X-Sheet-Width-Px", "X-Sheet-Height-Px")
                        .allowCredentials(false)
                        .maxAge(600);
            }
        };
    }
}
