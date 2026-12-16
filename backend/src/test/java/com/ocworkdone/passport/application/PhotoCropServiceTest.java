package com.ocworkdone.passport.application;

import com.ocworkdone.passport.domain.*;
import org.junit.jupiter.api.Test;
import java.awt.image.BufferedImage;
import static org.junit.jupiter.api.Assertions.*;

class PhotoCropServiceTest {
    @Test void rendersConfiguredExactPixelDimensionsFromValidatedCrop() {
        var preset=PhotoPreset.defaultPassport(); var source=new BufferedImage(900,1200,BufferedImage.TYPE_INT_RGB);
        var service=new PhotoCropService(null,null,new CropCalculator(CropFraming.defaults()));
        var out=service.render(source,new CropRectangle(200,100,700,900),preset);
        assertEquals(413,out.getWidth()); assertEquals(531,out.getHeight());
    }
}
