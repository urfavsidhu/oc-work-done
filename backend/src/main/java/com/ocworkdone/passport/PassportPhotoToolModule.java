package com.ocworkdone.passport;

import com.ocworkdone.tools.ToolAvailability;
import com.ocworkdone.tools.ToolDescriptor;
import com.ocworkdone.tools.ToolDescriptorProvider;
import org.springframework.stereotype.Component;

@Component
public class PassportPhotoToolModule implements ToolDescriptorProvider {

    @Override
    public ToolDescriptor descriptor() {
        return new ToolDescriptor(
                "passport-photo-maker",
                "Passport Photo Maker",
                "Prepare passport photo crops and A4 sheets locally.",
                "Photo",
                "/passport-photo",
                ToolAvailability.COMING_SOON);
    }
}
