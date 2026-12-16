import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import {
  areImageDimensionsSupported,
  getSheetCapacity,
  hasValidLayoutSettings,
  initialCrop,
  isSupportedImage,
  sourceDeltaFromPointer,
} from './workflow.ts';
import type { LayoutRequest } from '../../api/types.ts';

const defaultLayout: LayoutRequest = {
  paperWidthMm: 210,
  paperHeightMm: 297,
  photoWidthMm: 35,
  photoHeightMm: 45,
  dpi: 300,
  photosPerRow: 5,
  horizontalSpacingMm: 3,
  verticalSpacingMm: 3,
  topMarginMm: 10,
  minimumBottomMarginMm: 10,
  minimumSideMarginMm: 5,
};

describe('passport photo workflow geometry and validation', () => {
  it('creates a centered 7:9 crop for a portrait image', () => {
    const crop = initialCrop(1200, 1600, 7 / 9);
    assert.equal(crop.width, 1200);
    assert.equal(crop.height, 1542);
    assert.equal(crop.x, 0);
    assert.equal(crop.y, 29);
    assert.ok(Math.abs(crop.width / crop.height - 7 / 9) / (7 / 9) < 0.005);
  });

  it('fits a fixed-ratio crop inside landscape and long portrait sources', () => {
    for (const [width, height] of [
      [2400, 1200],
      [800, 3200],
      [600, 600],
    ]) {
      const crop = initialCrop(width, height, 7 / 9);
      assert.ok(crop.x >= 0 && crop.y >= 0);
      assert.ok(crop.x + crop.width <= width);
      assert.ok(crop.y + crop.height <= height);
      assert.ok(Math.abs(crop.width / crop.height - 7 / 9) / (7 / 9) < 0.005);
    }
  });

  it('matches the documented default A4 capacity', () => {
    assert.deepEqual(getSheetCapacity(defaultLayout), {
      columns: 5,
      rows: 5,
      configuredColumns: 5,
      total: 25,
    });
  });

  it('recomputes capacity when photo count per row or spacing changes', () => {
    const fewerPerRow = getSheetCapacity({ ...defaultLayout, photosPerRow: 3 });
    assert.equal(fewerPerRow.configuredColumns, 3);
    assert.equal(fewerPerRow.total, 15);
    const largerGap = getSheetCapacity({ ...defaultLayout, horizontalSpacingMm: 14 });
    assert.equal(largerGap.columns, 4);
    assert.equal(largerGap.total, 20);
  });

  it('rejects invalid spacing, row counts, and margins before sending a layout request', () => {
    assert.equal(hasValidLayoutSettings(defaultLayout), true);
    assert.equal(hasValidLayoutSettings({ ...defaultLayout, photosPerRow: 0 }), false);
    assert.equal(hasValidLayoutSettings({ ...defaultLayout, horizontalSpacingMm: -1 }), false);
    assert.equal(hasValidLayoutSettings({ ...defaultLayout, topMarginMm: 5001 }), false);
  });

  it('maps displayed crop movement to normalized source pixel coordinates', () => {
    assert.deepEqual(sourceDeltaFromPointer(25, 50, 250, 500, 1200, 2400), { x: 120, y: 240 });
    assert.deepEqual(sourceDeltaFromPointer(25, 50, 250, 500, 2400, 1200), { x: 240, y: 120 });
  });

  it('accepts JPEG and PNG within the request limit and rejects invalid files', () => {
    assert.equal(isSupportedImage({ type: 'image/jpeg', size: 1024 }), true);
    assert.equal(isSupportedImage({ type: 'image/png', size: 1024 }), true);
    assert.equal(isSupportedImage({ type: 'image/webp', size: 1024 }), false);
    assert.equal(isSupportedImage({ type: 'image/jpeg', size: 20 * 1024 * 1024 + 1 }), false);
  });

  it('enforces decoded image side and pixel limits', () => {
    assert.equal(areImageDimensionsSupported(8000, 5000), true);
    assert.equal(areImageDimensionsSupported(8001, 1000), false);
    assert.equal(areImageDimensionsSupported(7000, 7000), false);
    assert.equal(areImageDimensionsSupported(0, 800), false);
  });
});
