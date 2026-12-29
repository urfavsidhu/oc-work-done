export type ToolAvailability = 'AVAILABLE' | 'COMING_SOON' | 'UNAVAILABLE';

export interface ToolDescriptor {
  id: string;
  displayName: string;
  description: string;
  category: string;
  route: string;
  availability: ToolAvailability;
}

export interface ToolListResponse {
  tools: ToolDescriptor[];
}

export interface HealthResponse {
  status: string;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  code: string;
  title: string;
  detail: string;
  path: string;
  errors?: Array<{ field: string; code: string; message: string }>;
}

export interface PhotoPreset {
  id: string;
  displayName: string;
  widthMillimeters: number;
  heightMillimeters: number;
  dpi: number;
  outputWidthPixels: number;
  outputHeightPixels: number;
  aspectRatio: number;
}

export interface PresetListResponse {
  presets: PhotoPreset[];
}

export interface FaceDetection {
  bounds: { x: number; y: number; width: number; height: number };
  confidence: number;
  landmarks: Array<{ name: string; x: number; y: number }>;
}

export interface FaceDetectionResponse {
  status: 'DETECTED' | 'NO_FACE' | 'MULTIPLE_FACES' | 'LOW_CONFIDENCE';
  sourceWidth: number;
  sourceHeight: number;
  detections: FaceDetection[];
  warnings: string[];
}

export interface CropFailureResponse {
  code: string;
  message: string;
  status: string;
  warnings: string[];
  detections: FaceDetection[];
}

export interface AutoProcessManifest {
  status: 'COMPLETED';
  photoWidthPixels: number;
  photoHeightPixels: number;
  sheetWidthPixels: number;
  sheetHeightPixels: number;
  quantity: number;
  cropBounds: ManualCrop;
  warnings: string[];
}

export interface AutoProcessResult {
  manifest: AutoProcessManifest;
  crop: Blob;
  foreground: Blob;
  photo: Blob;
  sheet: Blob;
  pdf: Blob;
}

export interface ProcessingStepStatus {
  code: string;
  status: 'PENDING' | 'RUNNING' | 'COMPLETED' | 'FAILED' | 'SKIPPED';
  errorCode: string | null;
}

export interface AutoProcessJobStatus {
  jobId: string;
  status: 'QUEUED' | 'RUNNING' | 'COMPLETED' | 'FAILED' | 'CANCELLED';
  steps: ProcessingStepStatus[];
  errorCode: string | null;
  message: string | null;
  failure: CropFailureResponse | null;
}

export interface ManualCrop {
  x: number;
  y: number;
  width: number;
  height: number;
}

export interface CropRequest {
  mode: 'AUTO' | 'MANUAL';
  presetId: string;
  selectedFaceIndex?: number;
  manualCrop?: ManualCrop;
}

export interface LayoutRequest {
  paperWidthMm: number;
  paperHeightMm: number;
  photoWidthMm: number;
  photoHeightMm: number;
  dpi: number;
  photosPerRow: number;
  horizontalSpacingMm: number;
  verticalSpacingMm: number;
  topMarginMm: number;
  minimumBottomMarginMm: number;
  minimumSideMarginMm: number;
}
