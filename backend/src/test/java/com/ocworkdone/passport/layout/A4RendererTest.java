package com.ocworkdone.passport.layout;

import org.junit.jupiter.api.Test;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class A4RendererTest {
    @Test void rendersWhiteExactA4CanvasAndScaledPreviewWithoutResizingPhotoTiles() {
        LayoutConfig config=LayoutConfig.defaults();
        LayoutResult layout=new A4LayoutCalculator().calculate(5,config);
        List<BufferedImage> photos=new ArrayList<>();
        for(int i=0;i<5;i++) {
            BufferedImage photo=new BufferedImage(413,531,BufferedImage.TYPE_INT_RGB);
            var g=photo.createGraphics(); try { g.setColor(Color.RED); g.fillRect(0,0,photo.getWidth(),photo.getHeight()); } finally { g.dispose(); }
            photos.add(photo);
        }
        RenderedSheet result=new A4Renderer().render(layout,photos);
        assertEquals(2480,result.fullResolution().getWidth()); assertEquals(3508,result.fullResolution().getHeight());
        assertEquals(1240,result.preview().getWidth()); assertEquals(1754,result.preview().getHeight());
        assertEquals(Color.WHITE.getRGB(),result.fullResolution().getRGB(0,0));
        PhotoPlacement first=layout.placements().getFirst();
        assertEquals(Color.RED.getRGB(),result.fullResolution().getRGB(first.xPixels(),first.yPixels()));
        assertEquals(Color.WHITE.getRGB(),result.fullResolution().getRGB(first.xPixels()-1,first.yPixels()));
    }

    @Test void rejectsIncorrectNumberOrDimensionsInsteadOfStretching() {
        LayoutConfig config=LayoutConfig.defaults();
        LayoutResult layout=new A4LayoutCalculator().calculate(1,config);
        A4Renderer renderer=new A4Renderer();
        assertEquals("PHOTO_COUNT_MISMATCH",assertThrows(LayoutValidationException.class,()->renderer.render(layout,List.of())).code());
        BufferedImage wrongSize=new BufferedImage(100,100,BufferedImage.TYPE_INT_RGB);
        assertEquals("PHOTO_DIMENSIONS_MISMATCH",assertThrows(LayoutValidationException.class,()->renderer.render(layout,List.of(wrongSize))).code());
    }
}
