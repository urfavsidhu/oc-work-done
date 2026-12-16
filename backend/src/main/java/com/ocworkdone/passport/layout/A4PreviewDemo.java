package com.ocworkdone.passport.layout;

import com.ocworkdone.passport.domain.PhotoPreset;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/** Generates a repeatable A4 preview with illustrated synthetic portraits and no personal photos. */
public final class A4PreviewDemo {
    private A4PreviewDemo() { }

    public static void main(String[] args) throws IOException {
        if (args.length > 1) throw new IllegalArgumentException("Usage: A4PreviewDemo [output-directory]");
        Path directory = args.length == 1 ? Path.of(args[0]) : Path.of("output", "a4-preview");
        LayoutConfig config = LayoutConfig.defaults();
        A4LayoutCalculator calculator = new A4LayoutCalculator();
        LayoutResult layout = calculator.calculate(25, config);
        List<BufferedImage> syntheticPortraits = new ArrayList<>(layout.photoCount());
        for (int index = 0; index < layout.photoCount(); index++) syntheticPortraits.add(illustration(index, config.photoPreset()));
        RenderedSheet rendered = new A4Renderer().render(layout, syntheticPortraits);
        Files.createDirectories(directory);
        ImageIO.write(rendered.fullResolution(), "png", directory.resolve("a4-sheet-full.png").toFile());
        ImageIO.write(rendered.preview(), "png", directory.resolve("a4-sheet-preview.png").toFile());
        System.out.printf("Generated synthetic A4 sheet (%d × %d) and preview (%d × %d) in %s%n",
                rendered.fullResolution().getWidth(), rendered.fullResolution().getHeight(), rendered.preview().getWidth(),
                rendered.preview().getHeight(), directory.toAbsolutePath());
    }

    private static BufferedImage illustration(int index, PhotoPreset preset) {
        BufferedImage image = new BufferedImage(preset.outputWidthPixels(), preset.outputHeightPixels(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(new Color(226, 239, 246)); g.fillRect(0, 0, image.getWidth(), image.getHeight());
            g.setColor(Color.getHSBColor((index * 0.137f) % 1f, 0.55f, 0.68f));
            g.fillOval(80, 285, 253, 310);
            g.fillRoundRect(37, 390, 339, 141, 120, 90);
            g.setColor(new Color(247, 207, 171)); g.fillOval(129, 82, 155, 188);
            g.setColor(new Color(67, 47, 39)); g.fillArc(125, 66, 164, 116, 0, 180);
            g.setColor(new Color(45, 45, 45)); g.fillOval(169, 166, 12, 8); g.fillOval(230, 166, 12, 8);
            g.setColor(new Color(150, 70, 70)); g.drawArc(184, 197, 42, 24, 205, 130);
        } finally { g.dispose(); }
        return image;
    }
}
