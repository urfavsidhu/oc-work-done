package com.ocworkdone.passport.image;

import org.junit.jupiter.api.Test;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import static org.junit.jupiter.api.Assertions.*;

class ImageLoaderTest {
    private final ImageLoader loader=new ImageLoader(new ImageLimits(1_000_000,1000,1000,500_000));
    private byte[] png(int w,int h) throws IOException { var image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB); var out=new ByteArrayOutputStream(); ImageIO.write(image,"png",out); return out.toByteArray(); }
    @Test void readsPngContentAndNormalizesToRgb() throws Exception {
        var decoded=loader.load(new ByteArrayInputStream(png(300,500)));
        assertEquals("png",decoded.format()); assertEquals(BufferedImage.TYPE_INT_RGB,decoded.image().getType());
    }
    @Test void ignoresFilenameAndRejectsUnsupportedContent() {
        assertThrows(ImageValidationException.class,()->loader.load(new ByteArrayInputStream("not an image".getBytes())));
    }
    @Test void rejectsOversizedEncodedDataBeforeDecode() {
        var small=new ImageLoader(new ImageLimits(8,1000,1000,500_000));
        assertThrows(ImageValidationException.class,()->small.load(new ByteArrayInputStream(new byte[9])));
    }
    @Test void rejectsExcessiveDecodedPixelsBeforeAllocation() throws Exception {
        var small=new ImageLoader(new ImageLimits(1_000_000,1000,1000,100));
        assertThrows(ImageValidationException.class,()->small.load(new ByteArrayInputStream(png(20,20))));
    }
    @Test void rejectsCorruptedImage() {
        assertThrows(ImageValidationException.class,()->loader.load(new ByteArrayInputStream(new byte[]{(byte)0x89,'P','N','G'})));
    }
    @Test void correctsJpegExifOrientationSix() throws Exception {
        BufferedImage image=new BufferedImage(40,20,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics(); g.setColor(Color.RED); g.fillRect(0,0,20,20); g.setColor(Color.BLUE); g.fillRect(20,0,20,20); g.dispose();
        ByteArrayOutputStream encoded=new ByteArrayOutputStream(); ImageIO.write(image,"jpeg",encoded);
        byte[] base=encoded.toByteArray(); byte[] exif={ (byte)0xff,(byte)0xe1,0,34,'E','x','i','f',0,0,'I','I',42,0,8,0,0,0,1,0,0x12,1,3,0,1,0,0,0,6,0,0,0,0,0,0 };
        ByteArrayOutputStream withExif=new ByteArrayOutputStream(); withExif.write(base,0,2); withExif.write(exif); withExif.write(base,2,base.length-2);
        var decoded=loader.load(new ByteArrayInputStream(withExif.toByteArray()));
        assertEquals(20,decoded.image().getWidth()); assertEquals(40,decoded.image().getHeight());
        assertTrue(decoded.image().getRGB(10,10)!=decoded.image().getRGB(10,30));
    }
}
