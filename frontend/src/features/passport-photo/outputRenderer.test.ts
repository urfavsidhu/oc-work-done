import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import type { LayoutRequest } from '../../api/types.ts';
import { addPngDpi, createA4Pdf, photoPixelPositions } from './outputRenderer.ts';

const layout: LayoutRequest = {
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

describe('local passport output rendering geometry', () => {
  it('uses independently rounded absolute positions and keeps partial rows at the 5 mm left edge', () => {
    const six = photoPixelPositions(6, layout, 413, 531);
    assert.deepEqual(
      six.slice(0, 5).map(({ x }) => x),
      [59, 508, 957, 1406, 1854],
    );
    assert.equal(six[5].x, 59);
    assert.equal(six[5].y, 685);
    assert.equal(six[0].width, 413);
    assert.equal(six[0].height, 531);
  });

  it('generates in-bounds placements for every supported quantity from one to capacity', () => {
    for (let count = 1; count <= 25; count += 1) {
      const positions = photoPixelPositions(count, layout, 413, 531);
      assert.equal(positions.length, count);
      assert.ok(positions.every((item) => item.x >= 59 && item.y >= 118));
      assert.ok(
        positions.every((item) => item.x + item.width <= 2480 && item.y + item.height <= 3508),
      );
      for (let rowStart = 0; rowStart < count; rowStart += 5)
        assert.equal(positions[rowStart].x, 59);
    }
  });

  it('writes configured print density into a PNG pHYs chunk', async () => {
    const png = new Uint8Array(33);
    png.set([137, 80, 78, 71, 13, 10, 26, 10]);
    png.set([0, 0, 0, 13, 73, 72, 68, 82], 8);
    const result = new Uint8Array(
      await (await addPngDpi(new Blob([png], { type: 'image/png' }), 300)).arrayBuffer(),
    );
    assert.equal(String.fromCharCode(...result.subarray(37, 41)), 'pHYs');
    const pixelsPerMeter =
      ((result[41] << 24) | (result[42] << 16) | (result[43] << 8) | result[44]) >>> 0;
    assert.equal(pixelsPerMeter, Math.round(300 / 0.0254));
    assert.equal(result[49], 1);
  });

  it('creates a one-page A4 PDF from the same sheet raster', async () => {
    const pdf = await createA4Pdf(
      new Uint8Array([255, 216, 255, 217]),
      2480,
      3508,
      210,
      297,
    ).arrayBuffer();
    const text = new TextDecoder().decode(pdf);
    assert.ok(text.startsWith('%PDF-1.4'));
    assert.ok(text.includes('/MediaBox [0 0 595.276 841.890]'));
    assert.ok(text.includes('/Width 2480 /Height 3508'));
    assert.ok(text.endsWith('%%EOF'));
  });
});
