import type { LayoutRequest, ManualCrop } from '../../api/types';

export const DEFAULT_PHOTO_QUANTITY = 6;

export type PassportWorkflowState =
  | 'IDLE'
  | 'VALIDATING'
  | 'CONNECTING'
  | 'PROCESSING'
  | 'NEEDS_USER_INPUT'
  | 'COMPLETED'
  | 'FAILED'
  | 'CANCELLED';

export function workflowStep(state: PassportWorkflowState): 1 | 2 | 3 {
  if (state === 'IDLE' || state === 'VALIDATING') return 1;
  if (state === 'COMPLETED') return 3;
  return 2;
}

/** A ref-backed instance prevents upload/drop/retry events from starting duplicate jobs. */
export class ProcessingRequestGate {
  private active = false;

  acquire(): boolean {
    if (this.active) return false;
    this.active = true;
    return true;
  }

  release(): void {
    this.active = false;
  }
}

export function a4PreviewRows(photoCount: number, photosPerRow: number): number[][] {
  if (!Number.isInteger(photoCount) || photoCount < 1 || !Number.isInteger(photosPerRow) || photosPerRow < 1) {
    return [];
  }
  return Array.from({ length: Math.ceil(photoCount / photosPerRow) }, (_, row) =>
    Array.from(
      { length: Math.min(photosPerRow, photoCount - row * photosPerRow) },
      (_item, column) => row * photosPerRow + column,
    ),
  );
}

export const MAX_UPLOAD_BYTES = 20 * 1024 * 1024;
export const MAX_IMAGE_SIDE = 8000;
export const MAX_IMAGE_PIXELS = 40_000_000;

export function initialCrop(width: number, height: number, aspectRatio: number): ManualCrop {
  const cropWidth = Math.floor(Math.min(width, height * aspectRatio));
  const cropHeight = Math.floor(cropWidth / aspectRatio);
  return {
    x: Math.floor((width - cropWidth) / 2),
    y: Math.floor((height - cropHeight) / 2),
    width: cropWidth,
    height: cropHeight,
  };
}

export function isSupportedImage(file: Pick<File, 'type' | 'size'>): boolean {
  return ['image/jpeg', 'image/png'].includes(file.type) && file.size <= MAX_UPLOAD_BYTES;
}

export function areImageDimensionsSupported(width: number, height: number): boolean {
  return (
    width > 0 &&
    height > 0 &&
    width <= MAX_IMAGE_SIDE &&
    height <= MAX_IMAGE_SIDE &&
    width * height <= MAX_IMAGE_PIXELS
  );
}

export function getSheetCapacity(layout: LayoutRequest) {
  const columns = Math.floor(
    (layout.paperWidthMm - 2 * layout.minimumSideMarginMm + layout.horizontalSpacingMm) /
      (layout.photoWidthMm + layout.horizontalSpacingMm),
  );
  const rows = Math.floor(
    (layout.paperHeightMm -
      layout.topMarginMm -
      layout.minimumBottomMarginMm +
      layout.verticalSpacingMm) /
      (layout.photoHeightMm + layout.verticalSpacingMm),
  );
  const configuredColumns = Math.min(columns, layout.photosPerRow);
  return {
    columns,
    rows,
    configuredColumns,
    total: Math.max(0, configuredColumns) * Math.max(0, rows),
  };
}

export function hasValidLayoutSettings(layout: LayoutRequest): boolean {
  return (
    Object.values(layout).every(Number.isFinite) &&
    layout.photosPerRow >= 1 &&
    layout.photosPerRow <= 25 &&
    layout.horizontalSpacingMm >= 0 &&
    layout.horizontalSpacingMm <= 500 &&
    layout.verticalSpacingMm >= 0 &&
    layout.verticalSpacingMm <= 500 &&
    layout.topMarginMm >= 0 &&
    layout.topMarginMm <= 5000
  );
}

export function sourceDeltaFromPointer(
  deltaX: number,
  deltaY: number,
  displayWidth: number,
  displayHeight: number,
  sourceWidth: number,
  sourceHeight: number,
) {
  return {
    x: (deltaX / displayWidth) * sourceWidth,
    y: (deltaY / displayHeight) * sourceHeight,
  };
}
