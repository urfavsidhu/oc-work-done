package com.ocworkdone.passport.demo;

import com.ocworkdone.passport.domain.*;
import com.ocworkdone.passport.image.*;
import com.ocworkdone.passport.application.PhotoCropService;

import java.io.*;
import java.nio.file.*;

/** Local manual-crop demonstration; arguments are input, output, x, y, width, height. */
public final class ManualCropDemo {
    private ManualCropDemo() { }
    public static void main(String[] args) throws Exception {
        if (args.length != 6) throw new IllegalArgumentException("Usage: <input-image> <output.jpg> <x> <y> <width> <height>");
        Path input=Path.of(args[0]), output=Path.of(args[1]);
        if (input.toAbsolutePath().equals(output.toAbsolutePath())) throw new IllegalArgumentException("Output must not overwrite the source image");
        LoadedImage loaded;
        try (InputStream stream=Files.newInputStream(input)) { loaded=new ImageLoader(ImageLimits.defaults()).load(stream); }
        CropRectangle crop=new CropRectangle(Integer.parseInt(args[2]),Integer.parseInt(args[3]),Integer.parseInt(args[4]),Integer.parseInt(args[5]));
        PhotoPreset preset=PhotoPreset.defaultPassport();
        CropCalculator calculator=new CropCalculator(CropFraming.defaults());
        CropResult validation=calculator.validateManual(crop,loaded.image().getWidth(),loaded.image().getHeight(),preset);
        if (!validation.successful()) throw new IllegalArgumentException("Manual crop rejected: "+validation.status()+" "+validation.warnings());
        PhotoCropService service=new PhotoCropService(null,null,calculator);
        var rendered=service.render(loaded.image(),crop,preset);
        Files.createDirectories(output.toAbsolutePath().getParent());
        try (OutputStream stream=Files.newOutputStream(output,StandardOpenOption.CREATE_NEW)) { service.writeJpeg(rendered,stream); }
        System.out.printf("Wrote %d × %d JPEG to %s%n",rendered.getWidth(),rendered.getHeight(),output.toAbsolutePath());
    }
}
