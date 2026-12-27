package com.ocworkdone.passport.application;

import com.ocworkdone.passport.domain.CropCalculator;
import com.ocworkdone.passport.domain.CropFraming;
import com.ocworkdone.passport.face.FaceDetector;
import com.ocworkdone.passport.face.YuNetFaceDetector;
import com.ocworkdone.passport.image.ImageLimits;
import com.ocworkdone.passport.image.ImageLoader;
import com.ocworkdone.passport.layout.A4LayoutCalculator;
import com.ocworkdone.passport.layout.A4Renderer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PassportProcessingConfiguration {
    @Bean ImageLoader passportImageLoader() { return new ImageLoader(ImageLimits.defaults()); }
    @Bean CropCalculator cropCalculator() { return new CropCalculator(CropFraming.defaults()); }
    @Bean
    @ConditionalOnProperty(name = "oc-work-done.face.model-path")
    FaceDetector yuNetFaceDetector(org.springframework.core.env.Environment environment) {
        return new YuNetFaceDetector(environment.getRequiredProperty("oc-work-done.face.model-path"));
    }
    @Bean @ConditionalOnMissingBean(FaceDetector.class) FaceDetector unavailableFaceDetector() { return new UnavailableFaceDetector(); }
    @Bean PhotoCropService photoCropService(ImageLoader loader, FaceDetector detector, CropCalculator calculator) {
        return new PhotoCropService(loader,detector,calculator);
    }
    @Bean A4LayoutCalculator a4LayoutCalculator() { return new A4LayoutCalculator(); }
    @Bean A4Renderer a4Renderer() { return new A4Renderer(); }
}
