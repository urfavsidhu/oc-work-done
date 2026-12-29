import type { LayoutRequest } from '../../api/types';

export interface PhotoPixelPosition {
  x: number;
  y: number;
  width: number;
  height: number;
}

/** Matches Java's absolute HALF_UP millimeter-to-pixel conversion for each placement. */
export function photoPixelPositions(
  quantity: number,
  layout: LayoutRequest,
  photoWidthPixels: number,
  photoHeightPixels: number,
): PhotoPixelPosition[] {
  const mmToPixels = (millimeters: number) => Math.floor((millimeters * layout.dpi) / 25.4 + 0.5);
  return Array.from({ length: quantity }, (_, index) => {
    const row = Math.floor(index / layout.photosPerRow);
    const column = index % layout.photosPerRow;
    return {
      x: mmToPixels(
        layout.minimumSideMarginMm + column * (layout.photoWidthMm + layout.horizontalSpacingMm),
      ),
      y: mmToPixels(layout.topMarginMm + row * (layout.photoHeightMm + layout.verticalSpacingMm)),
      width: photoWidthPixels,
      height: photoHeightPixels,
    };
  });
}

/** Renders only in browser memory. It never reads the original upload or calls an API. */
export async function renderPassportOutput(
  transparentForeground: Blob,
  backgroundColor: string,
  quantity: number,
  layout: LayoutRequest,
  photoWidthPixels: number,
  photoHeightPixels: number,
): Promise<{ photo: Blob; sheet: Blob }> {
  const photo = await renderPassportPhoto(
    transparentForeground,
    backgroundColor,
    photoWidthPixels,
    photoHeightPixels,
  );
  const sheet = await renderA4Sheet(photo, quantity, layout, photoWidthPixels, photoHeightPixels);
  return { photo, sheet: sheet.png };
}

export async function renderPassportPhoto(
  transparentForeground: Blob,
  backgroundColor: string,
  photoWidthPixels: number,
  photoHeightPixels: number,
): Promise<Blob> {
  if (!/^#[0-9a-fA-F]{6}$/.test(backgroundColor))
    throw new Error('Choose a six-digit background color.');
  const foreground = await createImageBitmap(transparentForeground);
  try {
    const photoCanvas = document.createElement('canvas');
    photoCanvas.width = photoWidthPixels;
    photoCanvas.height = photoHeightPixels;
    const photoContext = photoCanvas.getContext('2d', { alpha: false });
    if (!photoContext) throw new Error('The browser could not prepare the photo preview.');
    photoContext.fillStyle = backgroundColor;
    photoContext.fillRect(0, 0, photoWidthPixels, photoHeightPixels);
    photoContext.drawImage(foreground, 0, 0, photoWidthPixels, photoHeightPixels);

    return await addPngDpi(await canvasPng(photoCanvas), 300);
  } finally {
    foreground.close();
  }
}

export async function renderA4Sheet(
  photo: Blob,
  quantity: number,
  layout: LayoutRequest,
  photoWidthPixels: number,
  photoHeightPixels: number,
): Promise<{ png: Blob; pdf: Blob }> {
  if (!Number.isInteger(quantity) || quantity < 1 || quantity > 25)
    throw new Error('Choose between 1 and 25 photos.');
  const positions = photoPixelPositions(quantity, layout, photoWidthPixels, photoHeightPixels);
  const bitmap = await createImageBitmap(photo);
  try {
    const sheetCanvas = document.createElement('canvas');
    sheetCanvas.width = Math.floor((layout.paperWidthMm * layout.dpi) / 25.4 + 0.5);
    sheetCanvas.height = Math.floor((layout.paperHeightMm * layout.dpi) / 25.4 + 0.5);
    const sheetContext = sheetCanvas.getContext('2d', { alpha: false });
    if (!sheetContext) throw new Error('The browser could not prepare the A4 preview.');
    sheetContext.fillStyle = '#ffffff';
    sheetContext.fillRect(0, 0, sheetCanvas.width, sheetCanvas.height);
    for (const position of positions) {
      sheetContext.drawImage(bitmap, position.x, position.y, position.width, position.height);
    }
    const [png, jpeg] = await Promise.all([
      addPngDpi(await canvasPng(sheetCanvas), layout.dpi),
      canvasJpeg(sheetCanvas),
    ]);
    return {
      png,
      pdf: createA4Pdf(
        new Uint8Array(await jpeg.arrayBuffer()),
        sheetCanvas.width,
        sheetCanvas.height,
        layout.paperWidthMm,
        layout.paperHeightMm,
      ),
    };
  } finally {
    bitmap.close();
  }
}

export function createA4Pdf(
  jpeg: Uint8Array,
  pixelWidth: number,
  pixelHeight: number,
  pageWidthMm: number,
  pageHeightMm: number,
): Blob {
  const pageWidth = (pageWidthMm * 72) / 25.4;
  const pageHeight = (pageHeightMm * 72) / 25.4;
  const encoder = new TextEncoder();
  const objects = [
    encoder.encode('<< /Type /Catalog /Pages 2 0 R >>'),
    encoder.encode('<< /Type /Pages /Kids [3 0 R] /Count 1 >>'),
    encoder.encode(
      `<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${pageWidth.toFixed(3)} ${pageHeight.toFixed(3)}] /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>`,
    ),
    concatBytes([
      encoder.encode(
        `<< /Type /XObject /Subtype /Image /Width ${pixelWidth} /Height ${pixelHeight} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpeg.length} >>\nstream\n`,
      ),
      jpeg,
      encoder.encode('\nendstream'),
    ]),
    (() => {
      const content = encoder.encode(
        `q\n${pageWidth.toFixed(3)} 0 0 ${pageHeight.toFixed(3)} 0 0 cm\n/Im0 Do\nQ`,
      );
      return concatBytes([
        encoder.encode(`<< /Length ${content.length} >>\nstream\n`),
        content,
        encoder.encode('\nendstream'),
      ]);
    })(),
  ];
  const chunks: Uint8Array[] = [encoder.encode('%PDF-1.4\n%OCWD\n')];
  const offsets = [0];
  let byteLength = chunks[0].length;
  objects.forEach((object, index) => {
    offsets.push(byteLength);
    const wrapped = concatBytes([
      encoder.encode(`${index + 1} 0 obj\n`),
      object,
      encoder.encode('\nendobj\n'),
    ]);
    chunks.push(wrapped);
    byteLength += wrapped.length;
  });
  const xrefOffset = byteLength;
  const xref = [
    `xref\n0 ${objects.length + 1}\n`,
    '0000000000 65535 f \n',
    ...offsets.slice(1).map((offset) => `${offset.toString().padStart(10, '0')} 00000 n \n`),
  ].join('');
  chunks.push(
    encoder.encode(
      `${xref}trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xrefOffset}\n%%EOF`,
    ),
  );
  return new Blob([concatBytes(chunks).buffer], { type: 'application/pdf' });
}

function canvasPng(canvas: HTMLCanvasElement): Promise<Blob> {
  return new Promise((resolve, reject) => {
    canvas.toBlob(
      (blob) =>
        blob ? resolve(blob) : reject(new Error('The browser could not encode the preview image.')),
      'image/png',
    );
  });
}

function canvasJpeg(canvas: HTMLCanvasElement): Promise<Blob> {
  return new Promise((resolve, reject) => {
    canvas.toBlob(
      (blob) =>
        blob ? resolve(blob) : reject(new Error('The browser could not encode the print preview.')),
      'image/jpeg',
      0.96,
    );
  });
}

function concatBytes(parts: Uint8Array<ArrayBufferLike>[]): Uint8Array<ArrayBuffer> {
  const output = new Uint8Array(
    new ArrayBuffer(parts.reduce((size, part) => size + part.length, 0)),
  );
  let offset = 0;
  for (const part of parts) {
    output.set(part, offset);
    offset += part.length;
  }
  return output;
}

/** Adds a PNG pHYs chunk so exported rasters carry their configured print density. */
export async function addPngDpi(blob: Blob, dpi: number): Promise<Blob> {
  const source = new Uint8Array(await blob.arrayBuffer());
  const signature = [137, 80, 78, 71, 13, 10, 26, 10];
  if (source.length < 33 || !signature.every((byte, index) => source[index] === byte))
    throw new Error('The browser returned an invalid PNG preview.');
  const pixelsPerMeter = Math.round(dpi / 0.0254);
  const chunk = new Uint8Array(21);
  writeUint32(chunk, 0, 9);
  chunk.set([112, 72, 89, 115], 4); // pHYs
  writeUint32(chunk, 8, pixelsPerMeter);
  writeUint32(chunk, 12, pixelsPerMeter);
  chunk[16] = 1; // pixels per meter
  writeUint32(chunk, 17, crc32(chunk.subarray(4, 17)));

  let insertion = 8;
  while (insertion + 12 <= source.length) {
    const length = readUint32(source, insertion);
    const type = String.fromCharCode(...source.subarray(insertion + 4, insertion + 8));
    if (type === 'pHYs') {
      const output = new Uint8Array(source.length - (length + 12) + chunk.length);
      output.set(source.subarray(0, insertion));
      output.set(chunk, insertion);
      output.set(source.subarray(insertion + length + 12), insertion + chunk.length);
      return new Blob([output], { type: 'image/png' });
    }
    insertion += length + 12;
    if (type === 'IHDR') break;
  }
  const output = new Uint8Array(source.length + chunk.length);
  output.set(source.subarray(0, insertion));
  output.set(chunk, insertion);
  output.set(source.subarray(insertion), insertion + chunk.length);
  return new Blob([output], { type: 'image/png' });
}

function writeUint32(bytes: Uint8Array, offset: number, value: number): void {
  bytes[offset] = (value >>> 24) & 255;
  bytes[offset + 1] = (value >>> 16) & 255;
  bytes[offset + 2] = (value >>> 8) & 255;
  bytes[offset + 3] = value & 255;
}

function readUint32(bytes: Uint8Array, offset: number): number {
  return (
    ((bytes[offset] << 24) |
      (bytes[offset + 1] << 16) |
      (bytes[offset + 2] << 8) |
      bytes[offset + 3]) >>>
    0
  );
}

function crc32(bytes: Uint8Array): number {
  let crc = 0xffffffff;
  for (const byte of bytes) {
    crc ^= byte;
    for (let bit = 0; bit < 8; bit += 1) crc = (crc >>> 1) ^ (crc & 1 ? 0xedb88320 : 0);
  }
  return (crc ^ 0xffffffff) >>> 0;
}
