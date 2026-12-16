package com.ocworkdone.passport.layout;

import com.ocworkdone.passport.domain.PhotoPreset;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Deterministic physical-unit layout calculator; it does not read or render images. */
public final class A4LayoutCalculator {
    private static final BigDecimal MM_PER_INCH = new BigDecimal("25.4");

    public LayoutResult calculate(int photoCount, LayoutConfig config) {
        if (config == null) throw new LayoutValidationException("INVALID_CONFIGURATION", "Layout configuration is required");
        if (photoCount < 1) throw new LayoutValidationException("NO_PHOTOS", "At least one photo is required");
        int maxColumns = capacity(config.paperSize().widthMillimeters()
                .subtract(config.minimumSideMarginMm().multiply(BigDecimal.valueOf(2))),
                config.photoPreset().widthMillimeters(), config.horizontalSpacingMm());
        int maxRows = capacity(config.paperSize().heightMillimeters()
                .subtract(config.topMarginMm()).subtract(config.minimumBottomMarginMm()),
                config.photoPreset().heightMillimeters(), config.verticalSpacingMm());
        if (maxColumns < 1 || maxRows < 1) {
            throw new LayoutValidationException("CONFIGURATION_DOES_NOT_FIT", "The photo and margins cannot fit on this paper size");
        }
        if (config.photosPerRow() > maxColumns) {
            throw new LayoutValidationException("ROW_DOES_NOT_FIT", "Configured photos per row exceed the sheet's column capacity");
        }
        int maxPhotoCapacity = Math.multiplyExact(config.photosPerRow(), maxRows);
        if (photoCount > maxPhotoCapacity) {
            throw new LayoutValidationException("PHOTO_CAPACITY_EXCEEDED", "Requested photos exceed the configured sheet capacity of " + maxPhotoCapacity);
        }

        BigDecimal photoWidth = config.photoPreset().widthMillimeters();
        BigDecimal photoHeight = config.photoPreset().heightMillimeters();
        int rows = (photoCount + config.photosPerRow() - 1) / config.photosPerRow();
        BigDecimal usedHeight = photoHeight.multiply(BigDecimal.valueOf(rows))
                .add(config.verticalSpacingMm().multiply(BigDecimal.valueOf(Math.max(0, rows - 1))));
        BigDecimal remainingBottom = config.paperSize().heightMillimeters().subtract(config.topMarginMm()).subtract(usedHeight);
        BigDecimal widestActualRow = rowWidth(Math.min(photoCount, config.photosPerRow()), photoWidth, config.horizontalSpacingMm());
        List<PhotoPlacement> placements = new ArrayList<>(photoCount);
        for (int index = 0; index < photoCount; index++) {
            int row = index / config.photosPerRow();
            int column = index % config.photosPerRow();
            int rowPhotoCount = Math.min(config.photosPerRow(), photoCount - row * config.photosPerRow());
            BigDecimal actualRowWidth = rowWidth(rowPhotoCount, photoWidth, config.horizontalSpacingMm());
            BigDecimal x = config.paperSize().widthMillimeters().subtract(actualRowWidth).divide(BigDecimal.valueOf(2));
            x = x.add(photoWidth.add(config.horizontalSpacingMm()).multiply(BigDecimal.valueOf(column)));
            BigDecimal y = config.topMarginMm().add(photoHeight.add(config.verticalSpacingMm()).multiply(BigDecimal.valueOf(row)));
            placements.add(new PhotoPlacement(index, row, column, x, y, photoWidth, photoHeight,
                    pixels(x, config.dpi()), pixels(y, config.dpi()), pixels(photoWidth, config.dpi()), pixels(photoHeight, config.dpi())));
        }
        validateRasterPlacements(placements, config);
        return new LayoutResult(config, photoCount, maxColumns, maxRows, maxPhotoCapacity,
                widestActualRow, usedHeight, remainingBottom, placements);
    }

    public static BigDecimal rowWidth(int photos, BigDecimal photoWidthMm, BigDecimal spacingMm) {
        if (photos < 1) return BigDecimal.ZERO;
        return photoWidthMm.multiply(BigDecimal.valueOf(photos))
                .add(spacingMm.multiply(BigDecimal.valueOf(photos - 1)));
    }

    private static int capacity(BigDecimal available, BigDecimal item, BigDecimal gap) {
        if (available.signum() < 0 || item.signum() <= 0) return 0;
        return available.add(gap).divideToIntegralValue(item.add(gap)).intValueExact();
    }

    /** Every absolute coordinate is independently rounded HALF_UP to avoid accumulating gap rounding error. */
    public static int pixels(BigDecimal millimeters, int dpi) {
        return millimeters.multiply(BigDecimal.valueOf(dpi)).divide(MM_PER_INCH, 0, RoundingMode.HALF_UP).intValueExact();
    }

    private static void validateRasterPlacements(List<PhotoPlacement> placements, LayoutConfig config) {
        int sheetWidth = pixels(config.paperSize().widthMillimeters(), config.dpi());
        int sheetHeight = pixels(config.paperSize().heightMillimeters(), config.dpi());
        for (int i = 0; i < placements.size(); i++) {
            PhotoPlacement current = placements.get(i);
            if (current.xPixels() < 0 || current.yPixels() < 0 || current.widthPixels() < 1 || current.heightPixels() < 1
                    || (long) current.xPixels() + current.widthPixels() > sheetWidth
                    || (long) current.yPixels() + current.heightPixels() > sheetHeight) {
                throw new LayoutValidationException("RASTER_PLACEMENT_OUT_OF_BOUNDS", "Rounded photo position falls outside the sheet raster");
            }
            for (int j = 0; j < i; j++) {
                PhotoPlacement other = placements.get(j);
                boolean overlap = current.xPixels() < other.xPixels() + other.widthPixels()
                        && other.xPixels() < current.xPixels() + current.widthPixels()
                        && current.yPixels() < other.yPixels() + other.heightPixels()
                        && other.yPixels() < current.yPixels() + current.heightPixels();
                if (overlap) throw new LayoutValidationException("RASTER_PLACEMENTS_OVERLAP", "Rounded photo positions overlap on the sheet raster");
            }
        }
    }
}
