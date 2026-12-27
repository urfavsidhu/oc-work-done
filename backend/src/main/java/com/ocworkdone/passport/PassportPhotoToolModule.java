package com.ocworkdone.passport;

import com.ocworkdone.tools.ToolAvailability;
import com.ocworkdone.tools.ToolDescriptor;
import com.ocworkdone.tools.ToolDescriptorProvider;
import org.springframework.stereotype.Component;
import org.springframework.core.env.Environment;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class PassportPhotoToolModule implements ToolDescriptorProvider {
    private final Environment environment;

    public PassportPhotoToolModule(Environment environment) { this.environment = environment; }

    @Override
    public ToolDescriptor descriptor() {
        return new ToolDescriptor(
                "passport-photo-maker",
                "Passport Photo Maker",
                "Prepare passport photo crops and A4 sheets with the configured processing engines.",
                "Photo",
                "/passport-photo",
                modelsPresent() ? ToolAvailability.AVAILABLE : ToolAvailability.COMING_SOON);
    }

    private boolean modelsPresent() {
        return modelExists("oc-work-done.face.model-path") && modelExists("oc-work-done.background.model-path");
    }

    private boolean modelExists(String property) {
        String value = environment.getProperty(property, "").trim();
        if (value.isEmpty()) return false;
        try { return Files.isRegularFile(Path.of(value)) && Files.size(Path.of(value)) > 0; }
        catch (RuntimeException | java.io.IOException exception) { return false; }
    }
}
