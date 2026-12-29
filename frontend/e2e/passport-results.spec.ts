import { expect, test, type Route } from '@playwright/test';
import { deflateSync } from 'node:zlib';

function crc32(data: Buffer): number {
  let crc = 0xffffffff;
  for (const byte of data) {
    crc ^= byte;
    for (let bit = 0; bit < 8; bit += 1) crc = (crc >>> 1) ^ (crc & 1 ? 0xedb88320 : 0);
  }
  return (crc ^ 0xffffffff) >>> 0;
}

function pngChunk(type: string, content: Buffer): Buffer {
  const kind = Buffer.from(type, 'ascii');
  const body = Buffer.concat([kind, content]);
  const size = Buffer.alloc(4);
  size.writeUInt32BE(content.length);
  const checksum = Buffer.alloc(4);
  checksum.writeUInt32BE(crc32(body));
  return Buffer.concat([size, body, checksum]);
}

function transparentFixturePng(): Buffer {
  const header = Buffer.alloc(13);
  header.writeUInt32BE(2, 0);
  header.writeUInt32BE(2, 4);
  header[8] = 8;
  header[9] = 6;
  const pixels = Buffer.from([0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0]);
  return Buffer.concat([
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    pngChunk('IHDR', header),
    pngChunk('IDAT', deflateSync(pixels)),
    pngChunk('IEND', Buffer.alloc(0)),
  ]);
}

const transparentPng = transparentFixturePng();

function multipartResult(): Buffer {
  const boundary = 'oc-v3-browser-result';
  const manifest = JSON.stringify({
    status: 'COMPLETED',
    photoWidthPixels: 413,
    photoHeightPixels: 531,
    sheetWidthPixels: 2480,
    sheetHeightPixels: 3508,
    quantity: 6,
    cropBounds: { x: 0, y: 0, width: 1, height: 1 },
    warnings: [],
  });
  const parts: Buffer[] = [];
  const addText = (name: string, value: string) => {
    parts.push(
      Buffer.from(
        `--${boundary}\r\nContent-Disposition: form-data; name="${name}"\r\nContent-Type: text/plain; charset=UTF-8\r\n\r\n${value}\r\n`,
      ),
    );
  };
  const addImage = (name: string) => {
    parts.push(
      Buffer.from(
        `--${boundary}\r\nContent-Disposition: form-data; name="${name}"; filename="${name}.png"\r\nContent-Type: image/png\r\n\r\n`,
      ),
    );
    parts.push(transparentPng);
    parts.push(Buffer.from('\r\n'));
  };
  addText('manifest', manifest);
  for (const name of ['crop', 'foreground', 'photo', 'sheet', 'pdf']) addImage(name);
  parts.push(Buffer.from(`--${boundary}--\r\n`));
  return Buffer.concat(parts);
}

test('automatic workflow renders local background and A4 changes without more processing requests', async ({
  page,
}) => {
  let jobStarts = 0;
  let resultReads = 0;
  let forbiddenProcessingCalls = 0;
  await page.route('http://127.0.0.1:18080/api/**', async (route: Route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname;
    if (path.endsWith('/health')) {
      await route.fulfill({ json: { status: 'ok' } });
      return;
    }
    if (path.endsWith('/tools')) {
      await route.fulfill({
        json: {
          tools: [
            {
              id: 'passport-photo-maker',
              displayName: 'Passport Photo Maker',
              description: 'Prepare passport photos and A4 sheets.',
              category: 'Photo',
              route: '/tools/passport-photo',
              availability: 'AVAILABLE',
            },
          ],
        },
      });
      return;
    }
    if (path.endsWith('/presets')) {
      await route.fulfill({
        json: {
          presets: [
            {
              id: '35x45mm',
              displayName: '35 × 45 mm',
              widthMillimeters: 35,
              heightMillimeters: 45,
              dpi: 300,
              outputWidthPixels: 413,
              outputHeightPixels: 531,
              aspectRatio: 7 / 9,
            },
          ],
        },
      });
      return;
    }
    if (path.endsWith('/auto-process/jobs') && request.method() === 'POST') {
      jobStarts += 1;
      await route.fulfill({ status: 202, json: { jobId: 'e2e-job' } });
      return;
    }
    if (path.endsWith('/e2e-job/result')) {
      resultReads += 1;
      await route.fulfill({
        status: 200,
        contentType: 'multipart/form-data; boundary=oc-v3-browser-result',
        body: multipartResult(),
      });
      return;
    }
    if (path.endsWith('/e2e-job')) {
      await route.fulfill({
        json: {
          jobId: 'e2e-job',
          status: 'COMPLETED',
          steps: [],
          errorCode: null,
          message: null,
          failure: null,
        },
      });
      return;
    }
    if (path.includes('/v1/passport/')) forbiddenProcessingCalls += 1;
    await route.fulfill({ status: 404, json: { detail: 'Unexpected test request' } });
  });

  await page.goto('/');
  await page.getByLabel('Open Passport Photo Maker workspace').first().click();
  await page.getByLabel('Choose a JPEG or PNG portrait').setInputFiles({
    name: 'transparent-fixture.png',
    mimeType: 'image/png',
    buffer: transparentPng,
  });
  await expect(page.getByRole('heading', { name: 'Your passport photos are ready' })).toBeVisible({
    timeout: 20_000,
  });
  await expect(page.getByText(/6 photos ·/)).toBeVisible();

  const photo = page.getByAltText('Individual passport photo with the selected background');
  await expect(photo).toBeVisible();
  await page.getByRole('button', { name: 'White background' }).click();
  await expect
    .poll(async () =>
      photo.evaluate((image: HTMLImageElement) => {
        const canvas = document.createElement('canvas');
        canvas.width = 1;
        canvas.height = 1;
        const context = canvas.getContext('2d');
        if (!context || !image.complete || image.naturalWidth === 0) return '';
        context.drawImage(image, 0, 0, 1, 1);
        return [...context.getImageData(0, 0, 1, 1).data].join(',');
      }),
    )
    .toBe('255,255,255,255');
  await page.getByRole('button', { name: 'Blue background' }).click();
  await expect
    .poll(async () =>
      photo.evaluate((image: HTMLImageElement) => {
        const canvas = document.createElement('canvas');
        canvas.width = 1;
        canvas.height = 1;
        const context = canvas.getContext('2d');
        if (!context || !image.complete || image.naturalWidth === 0) return '';
        context.drawImage(image, 0, 0, 1, 1);
        return [...context.getImageData(0, 0, 1, 1).data].join(',');
      }),
    )
    .toBe('37,99,235,255');
  await page.getByRole('button', { name: 'Add one photo' }).click();
  await expect(page.getByText(/7 photos ·/)).toBeVisible();
  await expect(page.getByAltText('Generated A4 photo sheet preview')).toBeVisible();

  await page.setViewportSize({ width: 390, height: 844 });
  await expect
    .poll(() => page.evaluate(() => document.documentElement.scrollWidth))
    .toBeLessThanOrEqual(390);
  await expect(page.getByAltText('Generated A4 photo sheet preview')).toBeVisible();
  expect(jobStarts).toBe(1);
  expect(resultReads).toBe(1);
  expect(forbiddenProcessingCalls).toBe(0);
});

test('straightening failure shows a clear recovery screen and avoids blind retry', async ({ page }) => {
  await page.route('http://127.0.0.1:18080/api/**', async (route: Route) => {
    const path = new URL(route.request().url()).pathname;
    if (path.endsWith('/health')) return route.fulfill({ json: { status: 'ok' } });
    if (path.endsWith('/tools')) return route.fulfill({ json: { tools: [] } });
    if (path.endsWith('/presets')) return route.fulfill({ json: { presets: [] } });
    if (path.endsWith('/auto-process/jobs') && route.request().method() === 'POST')
      return route.fulfill({ status: 202, json: { jobId: 'tilt-job' } });
    if (path.endsWith('/tilt-job')) return route.fulfill({ json: {
      jobId: 'tilt-job', status: 'FAILED', steps: [
        { code: 'VALIDATE_UPLOAD', status: 'COMPLETED', errorCode: null },
        { code: 'DETECT_FACE', status: 'COMPLETED', errorCode: null },
        { code: 'ANALYZE_HEAD_ORIENTATION', status: 'COMPLETED', errorCode: null },
        { code: 'STRAIGHTEN_PHOTO', status: 'FAILED', errorCode: 'EXCESSIVE_HEAD_TILT' },
      ], errorCode: 'EXCESSIVE_HEAD_TILT', message: 'Alignment failed.', failure: {
        code: 'EXCESSIVE_HEAD_TILT',
        message: 'The head tilt is outside the automatic correction range.',
        status: 'EXCESSIVE_HEAD_TILT',
        warnings: ['EXCESSIVE_HEAD_TILT'],
        detections: [],
      },
    } });
    return route.fulfill({ status: 404, json: { detail: 'Unexpected test request' } });
  });
  await page.goto('/');
  await page.getByLabel('Open Passport Photo Maker workspace').first().click();
  await page.getByLabel('Choose a JPEG or PNG portrait').setInputFiles({
    name: 'portrait.png', mimeType: 'image/png', buffer: transparentPng,
  });
  await expect(page.getByRole('heading', { name: 'This portrait could not be straightened' })).toBeVisible({ timeout: 20_000 });
  await expect(page.getByRole('button', { name: 'Choose another photo' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Retry processing' })).toHaveCount(0);
});
