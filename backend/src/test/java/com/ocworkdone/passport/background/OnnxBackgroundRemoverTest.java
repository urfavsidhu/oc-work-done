package com.ocworkdone.passport.background;

import com.ocworkdone.shared.exceptions.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import static org.junit.jupiter.api.Assertions.*;

class OnnxBackgroundRemoverTest {
    @TempDir Path tempDir;

    @Test void reportsAnExplicitErrorWhenModelIsMissing() {
        OnnxBackgroundRemover remover = new OnnxBackgroundRemover("target/missing-modnet.onnx");
        ApiException error = assertThrows(ApiException.class, () -> remover.remove(syntheticPortrait(), Color.BLUE));
        assertEquals("BACKGROUND_MODEL_UNAVAILABLE", error.code());
    }

    @Test void rejectsInvalidOnnxFilesWithoutLeakingNativeSessions() throws Exception {
        Path invalid = tempDir.resolve("invalid.onnx");
        Files.write(invalid, new byte[]{1, 2, 3, 4}, StandardOpenOption.CREATE_NEW);
        OnnxBackgroundRemover remover = new OnnxBackgroundRemover(invalid.toString());
        ApiException error = assertThrows(ApiException.class, () -> remover.remove(syntheticPortrait(), Color.WHITE));
        assertEquals("BACKGROUND_MODEL_UNAVAILABLE", error.code());
        remover.close();
    }

    @Test void realModelRunsRepeatedlyAndPreservesExactDimensionsWhenConfigured() throws Exception {
        String configuredPath = System.getProperty("oc.work.done.modnet.path", "");
        Assumptions.assumeTrue(!configuredPath.isBlank() && Files.isRegularFile(Path.of(configuredPath)),
                "Set -Doc.work.done.modnet.path to the pinned local MODNet ONNX artifact.");
        OnnxBackgroundRemover remover = new OnnxBackgroundRemover(configuredPath);
        BufferedImage source = syntheticPortrait();
        try {
            long start = System.nanoTime();
            BufferedImage first = remover.remove(source, new Color(0x25, 0x63, 0xEB));
            long firstMs = (System.nanoTime() - start) / 1_000_000;
            start = System.nanoTime();
            BufferedImage second = remover.remove(source, Color.WHITE);
            long repeatMs = (System.nanoTime() - start) / 1_000_000;
            assertEquals(413, first.getWidth());
            assertEquals(531, first.getHeight());
            assertEquals(413, second.getWidth());
            assertEquals(531, second.getHeight());
            assertNotEquals(first.getRGB(0, 0), second.getRGB(0, 0));
            System.out.printf("MODNet synthetic inference: first=%dms repeated=%dms JVM-used=%dMiB%n",
                    firstMs, repeatMs, (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576);
            first.flush(); second.flush();
        } finally { source.flush(); remover.close(); }
    }

    private static BufferedImage syntheticPortrait() {
        BufferedImage image = new BufferedImage(413, 531, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            graphics.setColor(new Color(190, 175, 145)); graphics.fillRect(0, 0, 413, 531);
            graphics.setColor(new Color(35, 45, 60)); graphics.fillRoundRect(100, 300, 215, 250, 70, 70);
            graphics.setColor(new Color(185, 125, 95)); graphics.fillOval(125, 60, 165, 210);
            graphics.setColor(new Color(45, 35, 30)); graphics.fillArc(110, 45, 195, 150, 0, 180);
        } finally { graphics.dispose(); }
        return image;
    }
}
