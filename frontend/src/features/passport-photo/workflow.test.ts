import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import {
  a4PreviewRows,
  areImageDimensionsSupported,
  DEFAULT_PHOTO_QUANTITY,
  getSheetCapacity,
  hasValidLayoutSettings,
  initialCrop,
  isSupportedImage,
  ProcessingRequestGate,
  sourceDeltaFromPointer,
  workflowStep,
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

  it('uses six initial photos, with the sixth starting the next left-aligned row', () => {
    assert.equal(DEFAULT_PHOTO_QUANTITY, 6);
    assert.deepEqual(a4PreviewRows(DEFAULT_PHOTO_QUANTITY, 5), [[0, 1, 2, 3, 4], [5]]);
  });

  it('left-aligns incomplete A4 preview rows in row-major order', () => {
    assert.deepEqual(a4PreviewRows(3, 5), [[0, 1, 2]]);
    assert.deepEqual(a4PreviewRows(5, 5), [[0, 1, 2, 3, 4]]);
    assert.deepEqual(a4PreviewRows(6, 5), [[0, 1, 2, 3, 4], [5]]);
    assert.deepEqual(a4PreviewRows(8, 5), [[0, 1, 2, 3, 4], [5, 6, 7]]);
    assert.deepEqual(a4PreviewRows(13, 5), [[0, 1, 2, 3, 4], [5, 6, 7, 8, 9], [10, 11, 12]]);
    assert.deepEqual(a4PreviewRows(25, 5).at(-1), [20, 21, 22, 23, 24]);
    assert.deepEqual(a4PreviewRows(0, 5), []);
  });

  it('derives exactly three workflow steps from the explicit state', () => {
    assert.equal(workflowStep('IDLE'), 1);
    assert.equal(workflowStep('VALIDATING'), 1);
    for (const state of ['CONNECTING', 'PROCESSING', 'NEEDS_USER_INPUT', 'FAILED', 'CANCELLED'] as const) {
      assert.equal(workflowStep(state), 2);
    }
    assert.equal(workflowStep('COMPLETED'), 3);
  });

  it('uses a single-flight request gate to prevent duplicate automatic jobs', () => {
    const gate = new ProcessingRequestGate();
    assert.equal(gate.acquire(), true);
    assert.equal(gate.acquire(), false);
    gate.release();
    assert.equal(gate.acquire(), true);
    gate.release();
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
