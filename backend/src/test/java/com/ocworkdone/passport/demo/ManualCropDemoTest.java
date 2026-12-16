package com.ocworkdone.passport.demo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ManualCropDemoTest {
    @TempDir Path directory;

    @Test void demoWritesExactSizedOutputFromSyntheticNonSensitivePng() throws Exception {
        Path input=directory.resolve("synthetic.png"), output=directory.resolve("result.jpg");
        BufferedImage synthetic=new BufferedImage(1200,1600,BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics=synthetic.createGraphics();
        try { graphics.setColor(new Color(235,220,200)); graphics.fillRect(0,0,1200,1600); graphics.setColor(new Color(80,110,150)); graphics.fillOval(390,250,420,500); }
        finally { graphics.dispose(); }
        ImageIO.write(synthetic,"png",input.toFile());

        ManualCropDemo.main(new String[]{input.toString(),output.toString(),"250","200","700","900"});

        BufferedImage result=ImageIO.read(output.toFile());
        assertEquals(413,result.getWidth()); assertEquals(531,result.getHeight());
        assertTrue(java.nio.file.Files.size(output)>0);
    }
}
