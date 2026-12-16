package com.ocworkdone.passport.layout;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import javax.imageio.ImageIO;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class A4PreviewDemoTest {
    @TempDir Path directory;

    @Test void demoGeneratesFullAndPreviewPngsFromSyntheticIllustrations() throws Exception {
        A4PreviewDemo.main(new String[]{directory.toString()});
        var full=ImageIO.read(directory.resolve("a4-sheet-full.png").toFile());
        var preview=ImageIO.read(directory.resolve("a4-sheet-preview.png").toFile());
        assertEquals(2480,full.getWidth()); assertEquals(3508,full.getHeight());
        assertEquals(1240,preview.getWidth()); assertEquals(1754,preview.getHeight());
    }
}
