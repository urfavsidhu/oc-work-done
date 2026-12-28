package com.ocworkdone.passport.image;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Iterator;

/** Content-driven JPEG/PNG decoder with pre-decode limits and EXIF orientation normalization. */
public final class ImageLoader {
    private final ImageLimits limits;
    public ImageLoader(ImageLimits limits) { this.limits = limits; }

    public LoadedImage load(InputStream source) {
        return load(source, new ImageLoadObserver() { });
    }

    public LoadedImage load(InputStream source, ImageLoadObserver observer) {
        if (observer == null) throw new IllegalArgumentException("An image load observer is required.");
        byte[] bytes;
        try { bytes = readBounded(source, limits.maximumEncodedBytes()); }
        catch (IOException ex) { throw new ImageValidationException("INVALID_IMAGE", "Unable to read image data"); }
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (input == null) throw new ImageValidationException("Image data is empty or unsupported");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new ImageValidationException("UNSUPPORTED_IMAGE_FORMAT", "Only JPEG and PNG images are supported");
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String format = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
                if (!format.equals("jpeg") && !format.equals("jpg") && !format.equals("png"))
                    throw new ImageValidationException("UNSUPPORTED_IMAGE_FORMAT", "Only JPEG and PNG images are supported");
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width < 1 || height < 1 || width > limits.maximumWidth() || height > limits.maximumHeight()
                        || (long) width * height > limits.maximumPixels())
                    throw new ImageValidationException("IMAGE_DIMENSIONS_EXCEEDED", "Image dimensions exceed the configured limits");
                observer.imageValidated();
                BufferedImage decoded = reader.read(0);
                if (decoded == null) throw new ImageValidationException("CORRUPTED_IMAGE", "Image data is corrupted or incomplete");
                BufferedImage rgb = orientAndNormalize(decoded, exifOrientation(bytes));
                observer.orientationNormalized();
                return new LoadedImage(rgb, format.equals("jpg") ? "jpeg" : format);
            } catch (IOException | RuntimeException ex) {
                if (ex instanceof ImageValidationException validation) throw validation;
                throw new ImageValidationException("CORRUPTED_IMAGE", "Image data is corrupted or cannot be decoded");
            } finally { reader.dispose(); }
        } catch (IOException ex) { throw new ImageValidationException("CORRUPTED_IMAGE", "Image data is corrupted or cannot be decoded"); }
    }

    private static byte[] readBounded(InputStream source, long limit) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream(); byte[] buffer = new byte[8192]; long count = 0;
        for (int read; (read = source.read(buffer)) != -1;) {
            count += read; if (count > limit) throw new ImageValidationException("IMAGE_TOO_LARGE", "Image file exceeds the configured byte limit");
            output.write(buffer, 0, read);
        }
        if (count == 0) throw new ImageValidationException("UNSUPPORTED_IMAGE_FORMAT", "Image data is empty or unsupported");
        return output.toByteArray();
    }

    private static BufferedImage orientAndNormalize(BufferedImage source, int orientation) {
        boolean swap = orientation >= 5 && orientation <= 8;
        int w = swap ? source.getHeight() : source.getWidth(), h = swap ? source.getWidth() : source.getHeight();
        BufferedImage target = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = target.createGraphics();
        try {
            java.awt.geom.AffineTransform tx = switch (orientation) {
                case 2 -> new java.awt.geom.AffineTransform(-1, 0, 0, 1, w, 0);
                case 3 -> new java.awt.geom.AffineTransform(-1, 0, 0, -1, w, h);
                case 4 -> new java.awt.geom.AffineTransform(1, 0, 0, -1, 0, h);
                case 5 -> new java.awt.geom.AffineTransform(0, 1, 1, 0, 0, 0);
                case 6 -> new java.awt.geom.AffineTransform(0, 1, -1, 0, w, 0);
                case 7 -> new java.awt.geom.AffineTransform(0, -1, -1, 0, w, h);
                case 8 -> new java.awt.geom.AffineTransform(0, -1, 1, 0, 0, h);
                default -> new java.awt.geom.AffineTransform();
            };
            g.drawImage(source, tx, null);
        } finally { g.dispose(); source.flush(); }
        return target;
    }

    // Read TIFF orientation tag 0x0112 from JPEG APP1 Exif segment without trusting metadata lengths.
    private static int exifOrientation(byte[] b) {
        if (b.length < 4 || (b[0] & 255) != 0xff || (b[1] & 255) != 0xd8) return 1;
        int p = 2;
        while (p + 4 <= b.length && (b[p] & 255) == 0xff) {
            int marker = b[p + 1] & 255; if (marker == 0xda || marker == 0xd9) break;
            int len = ((b[p + 2] & 255) << 8) | (b[p + 3] & 255); int start = p + 4, end = p + 2 + len;
            if (len < 2 || end > b.length) return 1;
            if (marker == 0xe1 && len >= 14 && b[start] == 'E' && b[start+1] == 'x' && b[start+2] == 'i' && b[start+3] == 'f')
                return tiffOrientation(b, start + 6, end);
            p = end;
        }
        return 1;
    }
    private static int tiffOrientation(byte[] b, int start, int end) {
        if (start + 8 > end) return 1; boolean le = b[start] == 'I' && b[start+1] == 'I';
        if (!le && !(b[start] == 'M' && b[start+1] == 'M')) return 1;
        long offset = u32(b, start+4, le); if (offset > end-start-2) return 1;
        int ifd = start + (int) offset;
        int count = u16(b, ifd, le); if (count > 512) return 1;
        for (int i=0; i<count; i++) { int e=ifd+2+i*12; if (e+12>end) return 1;
            if (u16(b,e,le)==0x0112 && u16(b,e+2,le)==3 && u32(b,e+4,le)>=1) { int v=u16(b,e+8,le); return v>=1&&v<=8?v:1; }
        }
        return 1;
    }
    private static int u16(byte[] b,int p,boolean le) { return le ? (b[p]&255)|((b[p+1]&255)<<8) : ((b[p]&255)<<8)|(b[p+1]&255); }
    private static long u32(byte[] b,int p,boolean le) { return le ? (u16(b,p,true)&0xffffL)|((long)u16(b,p+2,true)<<16) : ((long)u16(b,p,false)<<16)|(u16(b,p+2,false)&0xffffL); }
}
