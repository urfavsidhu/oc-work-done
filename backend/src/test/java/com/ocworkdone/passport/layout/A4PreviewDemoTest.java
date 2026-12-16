package com.ocworkdone.passport.layout;

import org.junit.jupiter.api.Test;
import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class A4PreviewDemoTest {
    @Test void demoGeneratesFullAndPreviewPngsFromSyntheticIllustrations() throws Exception {
        Path directory=Files.createDirectories(Path.of("target", "test-output", UUID.randomUUID().toString()));
        A4PreviewDemo.main(new String[]{directory.toString()});
        var full=ImageIO.read(directory.resolve("a4-sheet-full.png").toFile());
        var preview=ImageIO.read(directory.resolve("a4-sheet-preview.png").toFile());
        assertEquals(2480,full.getWidth()); assertEquals(3508,full.getHeight());
        assertEquals(1240,preview.getWidth()); assertEquals(1754,preview.getHeight());
    }
}
