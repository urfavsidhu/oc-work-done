package com.ocworkdone.passport.layout;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;

/** Java2D renderer for already-cropped photos; input rasters are placed at native dimensions without resampling. */
public final class A4Renderer {
    private final int maximumPreviewWidth;
    public A4Renderer() { this(1240); }
    public A4Renderer(int maximumPreviewWidth) {
        if (maximumPreviewWidth < 1) throw new IllegalArgumentException("Preview width must be positive");
        this.maximumPreviewWidth = maximumPreviewWidth;
    }

    public RenderedSheet render(LayoutResult layout, List<BufferedImage> photos) {
        if (layout == null || photos == null || photos.size() != layout.photoCount()) {
            throw new LayoutValidationException("PHOTO_COUNT_MISMATCH", "The number of images must match the calculated layout");
        }
        int sheetWidth = A4LayoutCalculator.pixels(layout.config().paperSize().widthMillimeters(), layout.config().dpi());
        int sheetHeight = A4LayoutCalculator.pixels(layout.config().paperSize().heightMillimeters(), layout.config().dpi());
        if (layout.placements().size() != layout.photoCount()) {
            throw new LayoutValidationException("PLACEMENT_COUNT_MISMATCH", "Calculated placements do not match the requested photo count");
        }
        BufferedImage sheet = new BufferedImage(sheetWidth, sheetHeight, BufferedImage.TYPE_INT_RGB);
        var graphics = sheet.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, sheetWidth, sheetHeight);
            for (PhotoPlacement placement : layout.placements()) {
                BufferedImage photo = photos.get(placement.photoIndex());
                if (photo == null || photo.getWidth() != placement.widthPixels() || photo.getHeight() != placement.heightPixels()) {
                    throw new LayoutValidationException("PHOTO_DIMENSIONS_MISMATCH", "Each photo must already match its configured output pixel dimensions");
                }
                graphics.drawImage(photo, placement.xPixels(), placement.yPixels(), null);
            }
        } finally { graphics.dispose(); }
        int previewWidth = Math.min(maximumPreviewWidth, sheetWidth);
        int previewHeight = java.math.BigDecimal.valueOf(sheetHeight).multiply(java.math.BigDecimal.valueOf(previewWidth))
                .divide(java.math.BigDecimal.valueOf(sheetWidth), 0, java.math.RoundingMode.HALF_UP).intValueExact();
        BufferedImage preview = new BufferedImage(previewWidth, previewHeight, BufferedImage.TYPE_INT_RGB);
        var previewGraphics = preview.createGraphics();
        try {
            previewGraphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            previewGraphics.drawImage(sheet, 0, 0, previewWidth, previewHeight, null);
        } finally { previewGraphics.dispose(); }
        return new RenderedSheet(sheet, preview);
    }
}
