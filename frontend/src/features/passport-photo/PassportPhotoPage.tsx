import { useEffect, useMemo, useRef, useState, type MutableRefObject } from 'react';
import { Link } from 'react-router-dom';
import {
  ApiClientError,
  autoProcessPhoto,
  createLayout,
  getPresets,
  getApiMode,
  grantCloudPhotoConsent,
  hasCloudPhotoConsent,
  isCloudApiConfigured,
  prepareBackend,
  removePhotoBackground,
  revokeCloudPhotoConsent,
  type BackendConnectionState,
} from '../../api/client';
import { hasCurrentRemotePhotoConsent } from '../../api/remotePhotoConsent';
import type {
  AutoProcessJobStatus,
  FaceDetectionResponse,
  LayoutRequest,
  ManualCrop,
  PhotoPreset,
} from '../../api/types';
import { CropEditor } from './CropEditor';
import { CloudProcessingConsentDialog } from './CloudProcessingConsentDialog';
import { ProcessingPanel } from './ProcessingPanel';
import {
  areImageDimensionsSupported,
  a4PreviewRows,
  getSheetCapacity,
  hasValidLayoutSettings,
  initialCrop,
  isSupportedImage,
  ProcessingRequestGate,
  workflowStep,
  type PassportWorkflowState,
} from './workflow';

const DEFAULT_PRESET: PhotoPreset = {
  id: '35x45mm',
  displayName: '35 × 45 mm',
  widthMillimeters: 35,
  heightMillimeters: 45,
  dpi: 300,
  outputWidthPixels: 413,
  outputHeightPixels: 531,
  aspectRatio: 7 / 9,
};

const DEFAULT_LAYOUT: LayoutRequest = {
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

const WARNING_LABELS: Record<string, string> = {
  MODEL_UNAVAILABLE:
    'Automatic face detection is not available yet. You can continue with a manual crop.',
  NO_FACE_DETECTED: 'No face was detected. Adjust the crop manually to continue.',
  MULTIPLE_FACES: 'Several faces were found. Select the intended face before continuing.',
  MULTIPLE_FACES_REQUIRE_SELECTION: 'Select the face to frame, or continue with a manual crop.',
  LOW_DETECTION_CONFIDENCE: 'Face detection is uncertain. Review and adjust the crop manually.',
  FACE_TOO_SMALL:
    'The face is too small for a reliable automatic crop. Use a closer, higher-resolution image.',
  INSUFFICIENT_SOURCE_RESOLUTION: 'This image is too small for the selected 300 DPI photo preset.',
  FACE_NEAR_IMAGE_BOUNDARY: 'The face is too close to the image edge for the requested framing.',
  INVALID_CROP_REGION: 'The crop is outside the image or does not match the photo ratio.',
  ASPECT_RATIO_MISMATCH: 'The crop must keep the selected photo aspect ratio.',
  PHOTO_CAPACITY_EXCEEDED:
    'That number of photos does not fit on this sheet with the selected spacing.',
  LAYOUT_OUTPUT_TOO_LARGE: 'The requested sheet is too large to render safely.',
  LAYOUT_INPUT_PIXELS_EXCEEDED: 'The combined photo data exceeds the local processing limit.',
  REQUEST_TOO_LARGE: 'The upload exceeds the local request limit.',
  BACKGROUND_MODEL_UNAVAILABLE:
    'The configured portrait model is unavailable or invalid. Check the model setup and restart the backend.',
  BACKGROUND_PROCESSING_BUSY: 'Local portrait processing was interrupted. Please try again.',
  IMAGE_TOO_LARGE: 'The image is larger than the supported file limit.',
  IMAGE_DIMENSIONS_EXCEEDED: 'The image dimensions exceed the supported limit.',
  UNSUPPORTED_IMAGE_FORMAT: 'Choose a JPEG or PNG image.',
  CORRUPTED_IMAGE: 'This image could not be read. Try another JPEG or PNG file.',
};

function readOrientedSize(file: File): Promise<{ width: number; height: number }> {
  return createImageBitmap(file, { imageOrientation: 'from-image' }).then((bitmap) => {
    const size = { width: bitmap.width, height: bitmap.height };
    bitmap.close();
    return size;
  });
}

function warningText(code: string): string {
  return WARNING_LABELS[code] ?? code.replaceAll('_', ' ').toLowerCase();
}

function apiMessage(error: unknown): string {
  if (!(error instanceof ApiClientError)) return 'The image could not be processed. Try again.';
  if (error.code && WARNING_LABELS[error.code]) return WARNING_LABELS[error.code];
  return error.message;
}

function errorDetections(error: unknown): FaceDetectionResponse | null {
  if (!(error instanceof ApiClientError) || !error.details || !('detections' in error.details))
    return null;
  const status = error.details.status;
  return {
    status: status === 'NO_FACE' || status === 'NO_FACE_DETECTED'
      ? 'NO_FACE'
      : status === 'LOW_CONFIDENCE' ? 'LOW_CONFIDENCE'
        : status === 'DETECTED' ? 'DETECTED' : 'MULTIPLE_FACES',
    sourceWidth: 0,
    sourceHeight: 0,
    detections: error.details.detections,
    warnings: error.details.warnings,
  };
}

function clearController(controller: MutableRefObject<AbortController | null>): AbortController {
  controller.current?.abort();
  const next = new AbortController();
  controller.current = next;
  return next;
}

export function PassportPhotoPage() {
  const apiMode = getApiMode();
  const [preset, setPreset] = useState(DEFAULT_PRESET);
  const [presets, setPresets] = useState<PhotoPreset[]>([DEFAULT_PRESET]);
  const [presetError, setPresetError] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [sourceUrl, setSourceUrl] = useState('');
  const [sourceWidth, setSourceWidth] = useState(0);
  const [sourceHeight, setSourceHeight] = useState(0);
  const [crop, setCrop] = useState<ManualCrop | null>(null);
  const [detection, setDetection] = useState<FaceDetectionResponse | null>(null);
  const [selectedFace, setSelectedFace] = useState<number | null>(null);
  const [croppedBlob, setCroppedBlob] = useState<Blob | null>(null);
  const [cropUrl, setCropUrl] = useState('');
  const [backgroundBlob, setBackgroundBlob] = useState<Blob | null>(null);
  const [backgroundUrl, setBackgroundUrl] = useState('');
  const [backgroundColor, setBackgroundColor] = useState('#2563EB');
  const [useBackgroundResult, setUseBackgroundResult] = useState(false);
  const [sheetUrl, setSheetUrl] = useState('');
  const [pdfUrl, setPdfUrl] = useState('');
  const [fileError, setFileError] = useState('');
  const [processingError, setProcessingError] = useState('');
  const [processingJob, setProcessingJob] = useState<AutoProcessJobStatus | null>(null);
  const [processingErrorCode, setProcessingErrorCode] = useState('');
  const [workflowState, setWorkflowState] = useState<PassportWorkflowState>('IDLE');
  const [connectionState, setConnectionState] = useState<BackendConnectionState>('CONNECTING');
  const [manualEditing, setManualEditing] = useState(false);
  const [busy, setBusy] = useState<'file' | 'auto' | 'detect' | 'crop' | 'layout' | 'background' | null>(
    null,
  );
  const [dragActive, setDragActive] = useState(false);
  const [layout, setLayout] = useState(DEFAULT_LAYOUT);
  const [quantity, setQuantity] = useState(25);
  const [layoutWarning, setLayoutWarning] = useState('');
  const [cloudConsentGranted, setCloudConsentGranted] = useState(isCloudApiConfigured() && hasCloudPhotoConsent());
  const [cloudConsentPersisted, setCloudConsentPersisted] = useState(isCloudApiConfigured() && hasCurrentRemotePhotoConsent());
  const [cloudConsentStorageWarning, setCloudConsentStorageWarning] = useState('');
  const [cloudConsentDialogOpen, setCloudConsentDialogOpen] = useState(isCloudApiConfigured() && !hasCloudPhotoConsent());
  const inputRef = useRef<HTMLInputElement>(null);
  const layoutController = useRef<AbortController | null>(null);
  const backgroundController = useRef<AbortController | null>(null);
  const autoController = useRef<AbortController | null>(null);
  const requestVersion = useRef(0);
  const processingGate = useRef(new ProcessingRequestGate());
  const step = workflowStep(workflowState);

  useEffect(() => {
    let active = true;
    void prepareBackend((state) => {
      if (active) setConnectionState(state);
    }).then(() => getPresets().then((availablePresets) => {
      if (!active) return;
      setPresets(availablePresets);
      const defaultPreset = availablePresets.find((item) => item.id === DEFAULT_PRESET.id);
      if (defaultPreset) setPreset(defaultPreset);
    }).catch(() => {
      if (active) setPresetError('The backend preset list could not be loaded. The documented 35 × 45 mm default is shown.');
    })).catch(() => {
      // The upload remains available; readiness feedback is shown near the upload control.
    });
    return () => { active = false; };
  }, []);

  useEffect(
    () => () => {
      if (sourceUrl) URL.revokeObjectURL(sourceUrl);
    },
    [sourceUrl],
  );
  useEffect(() => () => { if (pdfUrl) URL.revokeObjectURL(pdfUrl); }, [pdfUrl]);
  useEffect(
    () => () => {
      if (cropUrl) URL.revokeObjectURL(cropUrl);
    },
    [cropUrl],
  );
  useEffect(
    () => () => {
      if (backgroundUrl) URL.revokeObjectURL(backgroundUrl);
    },
    [backgroundUrl],
  );
  useEffect(
    () => () => {
      if (sheetUrl) URL.revokeObjectURL(sheetUrl);
    },
    [sheetUrl],
  );
  useEffect(
    () => () => {
      requestVersion.current += 1;
      autoController.current?.abort();
      layoutController.current?.abort();
    },
    [],
  );

  const aspectRatio = preset.widthMillimeters / preset.heightMillimeters;
  const layoutRequest = useMemo(
    () => ({
      ...layout,
      photoWidthMm: preset.widthMillimeters,
      photoHeightMm: preset.heightMillimeters,
      dpi: preset.dpi,
    }),
    [layout, preset],
  );
  const capacity = useMemo(() => getSheetCapacity(layoutRequest), [layoutRequest]);
  const layoutValuesValid = hasValidLayoutSettings(layoutRequest);
  const quantityExceedsCapacity =
    layoutValuesValid &&
    (quantity > 25 || quantity > capacity.total || layout.photosPerRow > capacity.columns);
  const previewPhotoCount =
    Number.isInteger(quantity) && quantity > 0
      ? Math.min(quantity, Number.isFinite(capacity.total) ? capacity.total : 25)
      : 0;
  const previewColumns =
    Number.isInteger(layout.photosPerRow) && layout.photosPerRow > 0 ? layout.photosPerRow : 5;
  const previewRows = a4PreviewRows(previewPhotoCount, previewColumns);

  function invalidateDerivedState() {
    requestVersion.current += 1;
    layoutController.current?.abort();
    backgroundController.current?.abort();
    autoController.current?.abort();
    setBusy(null);
    setDetection(null);
    setSelectedFace(null);
    setCroppedBlob(null);
    setCropUrl('');
    setBackgroundBlob(null);
    setBackgroundUrl('');
    setUseBackgroundResult(false);
    setSheetUrl('');
    setPdfUrl('');
    setProcessingError('');
    setProcessingErrorCode('');
    setProcessingJob(null);
    setConnectionState('CONNECTING');
    setManualEditing(false);
    setLayoutWarning('');
    setWorkflowState('IDLE');
  }

  async function acceptFile(nextFile: File | undefined) {
    if (!nextFile) return;
    invalidateDerivedState();
    const version = requestVersion.current;
    setWorkflowState('VALIDATING');
    setBusy('file');
    setFileError('');
    const maximumFileMiB = isCloudApiConfigured() ? 8 : 20;
    if (nextFile.size > maximumFileMiB * 1024 * 1024) {
      setFileError(`The image must be ${maximumFileMiB} MiB or smaller for this backend.`);
      setBusy(null);
      setWorkflowState('IDLE');
      return;
    }
    if (!isSupportedImage(nextFile)) {
      setFileError('Choose a JPEG or PNG image.');
      setBusy(null);
      setWorkflowState('IDLE');
      return;
    }
    try {
      const dimensions = await readOrientedSize(nextFile);
      if (version !== requestVersion.current) return;
      if (!areImageDimensionsSupported(dimensions.width, dimensions.height)) {
        setFileError(
          'The oriented image dimensions exceed the supported 8000-pixel side or 40-megapixel limit.',
        );
        setBusy(null);
        setWorkflowState('IDLE');
        return;
      }
      const url = URL.createObjectURL(nextFile);
      setFile(nextFile);
      setSourceUrl(url);
      setSourceWidth(dimensions.width);
      setSourceHeight(dimensions.height);
      setCrop(initialCrop(dimensions.width, dimensions.height, aspectRatio));
      setManualEditing(false);
      setWorkflowState('IDLE');
      setBusy(null);
      if (apiMode === 'misconfigured') {
        setConnectionState('FAILED');
        setProcessingErrorCode('API_NOT_CONFIGURED');
        setProcessingError('The API address is not configured correctly. Set VITE_API_BASE_URL to the local API for development or the HTTPS Render API for production. The photo has not been sent.');
        setWorkflowState('FAILED');
      } else if (!isCloudApiConfigured() || hasCloudPhotoConsent()) {
        setCloudConsentGranted(isCloudApiConfigured());
        void startAutomaticProcessing('AUTO', nextFile, null);
      }
    } catch {
      if (version !== requestVersion.current) return;
      setFileError('This image could not be decoded. Try another JPEG or PNG.');
      setBusy(null);
      setWorkflowState('IDLE');
    }
  }

  async function startAutomaticProcessing(
    mode: 'AUTO' | 'MANUAL' = 'AUTO',
    photoFile: File | null = file,
    faceIndex: number | null = selectedFace,
  ) {
    if (!photoFile || !processingGate.current.acquire()) return;
    if (apiMode === 'misconfigured') {
      processingGate.current.release();
      setConnectionState('FAILED');
      setProcessingError('The API address is not configured correctly. Set VITE_API_BASE_URL before processing. The photo has not been sent.');
      setProcessingErrorCode('API_NOT_CONFIGURED');
      setWorkflowState('FAILED');
      return;
    }
    if (isCloudApiConfigured() && !hasCloudPhotoConsent()) {
      processingGate.current.release();
      setProcessingError('Confirm cloud processing below before sending this photo to the remote backend.');
      return;
    }
    if (mode === 'MANUAL' && !crop) {
      processingGate.current.release();
      setProcessingError('Adjust the crop rectangle before continuing.');
      return;
    }
    if (!Number.isInteger(quantity) || quantity < 1 || quantity > 25 || quantity > capacity.total) {
      processingGate.current.release();
      setProcessingError('Choose a whole number of copies that fits the A4 sheet (1–25).');
      setWorkflowState('NEEDS_USER_INPUT');
      return;
    }
    const version = requestVersion.current;
    const controller = clearController(autoController);
    setBusy('auto');
    setProcessingError('');
    setProcessingErrorCode('');
    setProcessingJob(null);
    setDetection(null);
    setManualEditing(false);
    setConnectionState('CONNECTING');
    setWorkflowState('CONNECTING');
    try {
      const result = await autoProcessPhoto(photoFile, {
        quantity,
        backgroundColor,
        presetId: preset.id,
        mode,
        ...(mode === 'AUTO' && faceIndex !== null ? { selectedFaceIndex: faceIndex } : {}),
        ...(mode === 'MANUAL' && crop ? { manualCrop: {
          x: Math.round(crop.x), y: Math.round(crop.y),
          width: Math.round(crop.width), height: Math.round(crop.height),
        } } : {}),
        layout: { ...layout, photoWidthMm: preset.widthMillimeters,
          photoHeightMm: preset.heightMillimeters, dpi: preset.dpi },
      }, controller.signal, (status) => {
        if (version === requestVersion.current) {
          setProcessingJob(status);
          setWorkflowState('PROCESSING');
        }
      }, (state) => {
        if (version === requestVersion.current) {
          setConnectionState(state);
          if (state === 'CONNECTED') setWorkflowState('PROCESSING');
          if (state === 'FAILED') setWorkflowState('FAILED');
        }
      });
      if (version !== requestVersion.current) return;
      setCroppedBlob(result.crop);
      setCrop(result.manifest.cropBounds);
      setCropUrl(URL.createObjectURL(result.crop));
      setBackgroundBlob(result.photo);
      setBackgroundUrl(URL.createObjectURL(result.photo));
      setUseBackgroundResult(true);
      setSheetUrl(URL.createObjectURL(result.sheet));
      setPdfUrl(URL.createObjectURL(result.pdf));
      setManualEditing(false);
      setWorkflowState('COMPLETED');
    } catch (error) {
      if (controller.signal.aborted || version !== requestVersion.current) return;
      setProcessingError(apiMessage(error));
      setProcessingErrorCode(error instanceof ApiClientError ? error.code ?? '' : 'PROCESSING_FAILED');
      const response = errorDetections(error);
      if (response) {
        setDetection(response);
        if (response.detections.length === 1) setSelectedFace(0);
      }
      setWorkflowState(response ? 'NEEDS_USER_INPUT' : 'FAILED');
    } finally {
      processingGate.current.release();
      if (version === requestVersion.current) setBusy(null);
    }
  }

  function clearImage() {
    invalidateDerivedState();
    setFile(null);
    setSourceUrl('');
    setSourceWidth(0);
    setSourceHeight(0);
    setCrop(null);
    setFileError('');
    if (inputRef.current) inputRef.current.value = '';
  }

  function acceptRemoteProcessingConsent() {
    const persisted = grantCloudPhotoConsent();
    setCloudConsentPersisted(persisted);
    setCloudConsentStorageWarning(persisted ? '' : 'Browser storage is unavailable. This consent will last only for this tab.');
    setCloudConsentGranted(true);
    setCloudConsentDialogOpen(false);
    if (file && workflowState === 'IDLE') void startAutomaticProcessing('AUTO');
  }

  function revokeRemoteProcessingConsent() {
    const removed = revokeCloudPhotoConsent();
    setCloudConsentGranted(false);
    setCloudConsentPersisted(false);
    setCloudConsentStorageWarning(removed ? '' : 'Browser storage could not confirm removal. Remote processing is blocked in this tab; check browser storage before using this browser again.');
    setCloudConsentDialogOpen(false);
    autoController.current?.abort();
    setProcessingError('Remote photo consent was revoked. No additional photo request will be started.');
    setProcessingErrorCode('CONSENT_REVOKED');
    setBusy(null);
    if (file) setWorkflowState('IDLE');
  }

  function chooseReplacement() {
    if (inputRef.current) inputRef.current.value = '';
    inputRef.current?.click();
  }

  async function renderSheet() {
    if (!croppedBlob || !cropUrl) return;
    if (
      !layoutValuesValid ||
      quantity < 1 ||
      quantity > 25 ||
      quantity > capacity.total ||
      layout.photosPerRow > capacity.columns
    ) {
      setLayoutWarning(
        'The selected quantity or row width does not fit within the configured A4 sheet.',
      );
      return;
    }
    const current = clearController(layoutController);
    const version = requestVersion.current;
    setBusy('layout');
    setProcessingError('');
    setLayoutWarning('');
    setSheetUrl('');
    setPdfUrl('');
    const chosenPhoto = useBackgroundResult && backgroundBlob ? backgroundBlob : croppedBlob;
    const photoFile = new File(
      [chosenPhoto],
      useBackgroundResult ? 'passport-photo.png' : 'passport-photo.jpg',
      { type: useBackgroundResult ? 'image/png' : 'image/jpeg' },
    );
    try {
      const result = await createLayout(photoFile, quantity, layoutRequest, current.signal);
      if (version !== requestVersion.current) return;
      setSheetUrl(URL.createObjectURL(result));
      setPdfUrl('');
      setWorkflowState('COMPLETED');
    } catch (error) {
      if (current.signal.aborted) return;
      setLayoutWarning(apiMessage(error));
    } finally {
      if (version === requestVersion.current) setBusy(null);
    }
  }

  async function renderBackground() {
    if (!croppedBlob) return;
    const current = clearController(backgroundController);
    const version = requestVersion.current;
    setBusy('background');
    setProcessingError('');
    setSheetUrl('');
    setBackgroundBlob(null);
    setBackgroundUrl('');
    setUseBackgroundResult(false);
    try {
      const source = new File([croppedBlob], 'passport-photo.jpg', { type: 'image/jpeg' });
      const result = await removePhotoBackground(source, backgroundColor, current.signal);
      if (version !== requestVersion.current) return;
      setBackgroundBlob(result);
      setBackgroundUrl(URL.createObjectURL(result));
      setUseBackgroundResult(false);
    } catch (error) {
      if (current.signal.aborted) return;
      setProcessingError(apiMessage(error));
    } finally {
      if (version === requestVersion.current) setBusy(null);
    }
  }

  function updateBackgroundColor(color: string) {
    setBackgroundColor(color);
    setBackgroundBlob(null);
    setBackgroundUrl('');
    setUseBackgroundResult(false);
    setSheetUrl('');
    setPdfUrl('');
  }

  function updateLayout<K extends keyof LayoutRequest>(key: K, value: number) {
    setLayout((previous) => ({ ...previous, [key]: value }));
    setSheetUrl('');
    setPdfUrl('');
    setLayoutWarning('');
  }

  function updateQuantity(value: number) {
    setQuantity(value);
    setSheetUrl('');
    setPdfUrl('');
  }

  function cancelRequest() {
    layoutController.current?.abort();
    backgroundController.current?.abort();
    autoController.current?.abort();
    setBusy(null);
    setProcessingError('The request was cancelled. You can adjust the photo or try again.');
    setProcessingErrorCode('CANCELLED');
    setWorkflowState('CANCELLED');
  }

  function printSheet() {
    if (!pdfUrl) return;
    const frame = document.createElement('iframe');
    let fallbackTimer: number | undefined;
    const cleanup = () => {
      if (fallbackTimer !== undefined) window.clearTimeout(fallbackTimer);
      frame.remove();
    };
    frame.title = 'Print-ready A4 passport photo sheet';
    frame.style.position = 'fixed';
    frame.style.width = '0';
    frame.style.height = '0';
    frame.style.border = '0';
    frame.src = pdfUrl;
    frame.onload = () => {
      const printWindow = frame.contentWindow;
      if (!printWindow) {
        cleanup();
        setProcessingError('The print preview could not be opened. Download the PDF and print it from a PDF viewer.');
        return;
      }
      printWindow.addEventListener('afterprint', cleanup, { once: true });
      fallbackTimer = window.setTimeout(() => {
        printWindow.removeEventListener('afterprint', cleanup);
        cleanup();
      }, 5 * 60 * 1000);
      window.setTimeout(() => {
        try {
          printWindow.focus();
          printWindow.print();
        } catch {
          printWindow.removeEventListener('afterprint', cleanup);
          cleanup();
          setProcessingError('The print dialog could not be opened. Download the PDF and print it from a PDF viewer.');
        }
      }, 250);
    };
    frame.onerror = () => {
      cleanup();
      setProcessingError('The print preview could not be loaded. Download the PDF and print it from a PDF viewer.');
    };
    document.body.append(frame);
  }

  const canAutoCrop = Boolean(
    detection &&
    detection.status !== 'NO_FACE' &&
    detection.status !== 'LOW_CONFIDENCE' &&
    detection.detections.length > 0 &&
    (detection.detections.length === 1 || selectedFace !== null),
  );
  const cropResolutionIsLow = Boolean(
    crop && (crop.width < preset.outputWidthPixels || crop.height < preset.outputHeightPixels),
  );

  return (
    <section className="passport-workspace">
      <div className="workspace-heading flex flex-col justify-between gap-4 md:flex-row md:items-end">
        <div>
          <Link className="workspace-back-link" to="/">
            ← Dashboard
          </Link>
          <p className="eyebrow mt-5">Passport Photo Maker</p>
          <h1 className="workspace-title">One Photo. All Done.</h1>
          <p className="workspace-intro">
            {apiMode === 'cloud'
              ? 'Upload your photo and get a print-ready A4 sheet. Processing runs on the configured cloud backend.'
              : apiMode === 'local'
                ? 'Upload your photo and get a print-ready A4 sheet. Processing stays on this device.'
                : 'Set the API address before processing. The selected photo will remain in this browser.'}
          </p>
        </div>
        <div className="mode-pill self-start md:self-auto" aria-live="polite">
          <span className="status-dot" aria-hidden="true" />
          {busy === 'auto' ? (apiMode === 'cloud' ? 'Processing on cloud backend' : 'Processing locally') : sheetUrl ? 'Ready to review' : apiMode === 'cloud' ? 'Cloud backend' : apiMode === 'local' ? 'Local processing' : 'API not configured'}
        </div>
      </div>

      <ol aria-label="Photo preparation steps" className="workflow-steps">
        {(['Upload Photo', 'Processing', 'Final Result'] as const).map((label, index) => (
          <li
            key={label}
            aria-current={step === index + 1 ? 'step' : undefined}
            className="flex items-center gap-2 text-xs font-semibold text-neutral-600 sm:gap-3 sm:text-sm"
          >
            <span className={`step-number shrink-0 ${step === index + 1 ? 'active' : ''}`}>
              {index + 1}
            </span>
            <span>{label}</span>
          </li>
        ))}
      </ol>

      {isCloudApiConfigured() && (
        <div className="privacy-note" role="status">
          <p>
            Remote processing sends your selected photograph to the configured HTTPS backend.{' '}
            {cloudConsentGranted && cloudConsentPersisted
              ? 'Consent is saved in this browser for the current policy version.'
              : cloudConsentGranted
                  ? 'Consent is active in this tab; browser storage was unavailable.'
                : 'Consent is required before a photograph is sent.'}
              {cloudConsentStorageWarning && <span className="block">{cloudConsentStorageWarning}</span>}
          </p>
          <button className="btn-quiet" onClick={() => setCloudConsentDialogOpen(true)} type="button">
            {cloudConsentGranted ? 'Review or revoke consent' : 'Review privacy details'}
          </button>
        </div>
      )}

      {presetError && (
        <p className="panel-soft p-3 text-sm text-amber-900" role="status">
          {presetError}
        </p>
      )}
      {step === 2 && file && (
        <ProcessingPanel
          connectionState={connectionState}
          error={processingError}
          errorCode={processingErrorCode}
          fileName={file.name}
          job={processingJob}
          onCancel={cancelRequest}
          onManualCrop={() => {
            setManualEditing(true);
            setWorkflowState('NEEDS_USER_INPUT');
          }}
          onRetry={() => void startAutomaticProcessing('AUTO')}
          onStartOver={clearImage}
          thumbnailUrl={sourceUrl}
          workflowState={workflowState}
        />
      )}

      {step === 1 && (
      <section aria-labelledby="input-heading" className="panel workspace-card">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p className="eyebrow">Step 1 · Image input</p>
            <h2 id="input-heading" className="mt-1 text-lg font-bold text-neutral-900">
              Add a photo
            </h2>
          </div>
          {file && (
            <button className="btn-quiet" onClick={clearImage} type="button">
              Clear photo
            </button>
          )}
        </div>
        <div className="mt-5 grid gap-3 rounded-xl border border-neutral-300 bg-neutral-100 p-4 sm:grid-cols-3">
          <label className="grid gap-1 text-sm text-neutral-700">
            Photo size
            <select className="field" onChange={(event) => {
              const selected = presets.find((item) => item.id === event.target.value) ?? DEFAULT_PRESET;
              setPreset(selected);
              if (sourceWidth && sourceHeight) setCrop(initialCrop(sourceWidth, sourceHeight, selected.aspectRatio));
            }} value={preset.id} disabled={busy !== null}>
              {presets.map((item) => <option key={item.id} value={item.id}>{item.displayName} · {item.dpi} DPI</option>)}
            </select>
          </label>
          <label className="grid gap-1 text-sm text-neutral-700">
            Background color
            <input aria-label="Background color" className="field h-10 p-1" disabled={busy !== null} onChange={(event) => updateBackgroundColor(event.currentTarget.value)} type="color" value={backgroundColor} />
          </label>
          <label className="grid gap-1 text-sm text-neutral-700">
            Copies on A4
            <input className="field" disabled={busy !== null} max="25" min="1" onChange={(event) => updateQuantity(event.currentTarget.valueAsNumber)} type="number" value={quantity} />
          </label>
        </div>
        {workflowState === 'VALIDATING' && (
          <p className="mt-4 text-sm text-neutral-600" role="status">Validating photograph and normalizing its orientation…</p>
        )}
        <p className="mt-3 text-sm text-neutral-600" role="status" aria-live="polite">
          {connectionState === 'CONNECTING' && 'Connecting to the processing server…'}
          {connectionState === 'WAITING' && 'Waiting for the server to become ready…'}
          {connectionState === 'CONNECTED' && 'Server connected and ready.'}
          {connectionState === 'FAILED' && 'Unable to connect. Please retry.'}
        </p>
        {!file ? (
          <>
            {apiMode === 'misconfigured' && (
              <p className="mt-4 rounded-lg border border-rose-300 bg-rose-50 p-3 text-sm leading-6 text-rose-950" role="alert">
                The API address is missing or invalid. Set `VITE_API_BASE_URL` to a loopback API for local development or the Render HTTPS API for production. No photo will be sent until this is fixed.
              </p>
            )}
            <div
              role="button"
              tabIndex={0}
              className={`upload-dropzone mx-auto mt-5 flex min-h-64 w-full max-w-3xl flex-col items-center justify-center rounded-xl border border-dashed px-5 py-8 text-center transition-colors ${dragActive ? 'border-neutral-500 bg-neutral-100' : 'border-neutral-400 bg-neutral-100 hover:border-neutral-400 hover:bg-neutral-200'}`}
              onClick={() => inputRef.current?.click()}
              onKeyDown={(event) => {
                if (event.key === 'Enter' || event.key === ' ') {
                  event.preventDefault();
                  inputRef.current?.click();
                }
              }}
              onDragEnter={(event) => {
                event.preventDefault();
                setDragActive(true);
              }}
              onDragLeave={(event) => {
                event.preventDefault();
                setDragActive(false);
              }}
              onDragOver={(event) => event.preventDefault()}
              onDrop={(event) => {
                event.preventDefault();
                setDragActive(false);
                void acceptFile(event.dataTransfer.files[0]);
              }}
            >
              <span
                aria-hidden="true"
                className="grid size-12 place-items-center rounded-xl bg-neutral-100 text-2xl text-neutral-700"
              >
                ↑
              </span>
              <span className="mt-4 text-xl font-semibold text-neutral-900">
                Drop your portrait here
              </span>
              <span className="mt-1 text-sm text-neutral-600">or choose a file to process automatically</span>
              <span className="mt-1 text-sm text-neutral-600">JPEG or PNG · Maximum {isCloudApiConfigured() ? '8' : '20'} MiB</span>
            </div>
            <input
              ref={inputRef}
              accept="image/jpeg,image/png"
              aria-label="Choose a JPEG or PNG portrait"
              className="sr-only"
              onChange={(event) => void acceptFile(event.currentTarget.files?.[0])}
              type="file"
            />
          </>
        ) : (
          <div className="mt-5 grid gap-5 lg:grid-cols-[minmax(0,1fr)_260px]">
            <div className="source-preview-stage flex min-h-56 items-center justify-center overflow-hidden rounded-xl border border-neutral-300 bg-neutral-100 p-3">
              <img
                alt="Original uploaded portrait"
                className="max-h-[320px] max-w-full rounded-lg object-contain"
                src={sourceUrl}
              />
            </div>
            <div className="flex flex-col justify-between gap-5">
              <div className="space-y-3 text-sm">
                <p className="break-all font-medium text-neutral-700">{file.name}</p>
                <p className="text-neutral-600">
                  {sourceWidth} × {sourceHeight} px <span className="text-neutral-600">·</span>{' '}
                  {(file.size / 1024 / 1024).toFixed(2)} MiB
                </p>
                <p className="rounded-lg border border-neutral-300 bg-neutral-100 p-3 text-xs leading-5 text-neutral-600">
                  Image orientation is normalized before crop coordinates are sent. {isCloudApiConfigured()
                    ? 'With current consent, the photo is processed by the configured remote backend and is not intentionally persisted by the application.'
                    : 'Your original file is not saved by the app.'}
                </p>
              </div>
              <div className="flex flex-wrap gap-2">
                <button
                  className="btn-secondary"
                  disabled={busy !== null}
                  onClick={chooseReplacement}
                  type="button"
                >
                  Replace
                </button>
                <input
                  ref={inputRef}
                  accept="image/jpeg,image/png"
                  aria-label="Replace with a JPEG or PNG portrait"
                  className="sr-only"
                  onChange={(event) => void acceptFile(event.currentTarget.files?.[0])}
                  type="file"
                />
              </div>
            </div>
          </div>
        )}
        {fileError && (
          <p className="mt-3 text-sm text-rose-200" role="alert">
            {fileError}
          </p>
        )}
      </section>
      )}

      {file && crop && manualEditing && step !== 3 && (
        <section aria-labelledby="crop-heading" className="panel workspace-card">
          <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
            <div>
              <p className="eyebrow">Advanced crop adjustment</p>
              <h2 id="crop-heading" className="mt-1 text-lg font-bold text-neutral-900">
                Review your framing
              </h2>
              <p className="mt-1 text-sm text-neutral-600">
                The guide keeps the selected photo ratio. Move it to include the full face and chin.
              </p>
            </div>
            <label className="flex items-center gap-2 text-sm text-neutral-600">
              Photo size
              <select
                aria-label="Photo size preset"
                className="field w-auto"
                onChange={(event) => {
                  const selected =
                    presets.find((item) => item.id === event.target.value) ?? DEFAULT_PRESET;
                  setPreset(selected);
                  setCrop(initialCrop(sourceWidth, sourceHeight, selected.aspectRatio));
                  setWorkflowState('NEEDS_USER_INPUT');
                  setCroppedBlob(null);
                  setBackgroundBlob(null);
                  setBackgroundUrl('');
                  setUseBackgroundResult(false);
                  setCropUrl('');
                  setSheetUrl('');
                }}
                value={preset.id}
              >
                {presets.map((item) => (
                  <option key={item.id} value={item.id}>
                    {item.displayName} · {item.dpi} DPI
                  </option>
                ))}
              </select>
            </label>
          </div>
          <div className="mt-5 grid gap-6 xl:grid-cols-[minmax(0,1fr)_280px]">
            <div className="min-w-0">
              <CropEditor
                aspectRatio={aspectRatio}
                crop={crop}
                detections={detection?.detections ?? []}
                imageUrl={sourceUrl}
                onCropChange={(next) => {
                  setCrop(next);
                  setWorkflowState('NEEDS_USER_INPUT');
                  setCroppedBlob(null);
                  setBackgroundBlob(null);
                  setBackgroundUrl('');
                  setUseBackgroundResult(false);
                  setCropUrl('');
                  setSheetUrl('');
                }}
                selectedFaceIndex={selectedFace}
                sourceHeight={sourceHeight}
                sourceWidth={sourceWidth}
              />
              {detection && detection.detections.length > 1 && (
                <fieldset className="mt-4 rounded-lg border border-neutral-300 p-3">
                  <legend className="px-1 text-sm font-semibold text-neutral-700">
                    Choose a face
                  </legend>
                  <div className="flex flex-wrap gap-2">
                    {detection.detections.map((face, index) => (
                      <button
                        aria-pressed={selectedFace === index}
                        className={`rounded-lg border px-3 py-2 text-sm ${selectedFace === index ? 'border-neutral-800 bg-neutral-100 text-neutral-900' : 'border-neutral-400 text-neutral-600'}`}
                        key={index}
                        onClick={() => setSelectedFace(index)}
                        type="button"
                      >
                        Face {index + 1} · {Math.round(face.confidence * 100)}%
                      </button>
                    ))}
                  </div>
                </fieldset>
              )}
            </div>
            <aside className="space-y-4">
              <div className="panel-soft p-4">
                  <h3 className="font-semibold text-neutral-900">Photo settings</h3>
                <dl className="mt-3 space-y-2 text-sm">
                  <div className="flex justify-between gap-2">
                    <dt className="text-neutral-600">Size</dt>
                    <dd>
                      {preset.widthMillimeters} × {preset.heightMillimeters} mm
                    </dd>
                  </div>
                  <div className="flex justify-between gap-2">
                    <dt className="text-neutral-600">Resolution</dt>
                    <dd>{preset.dpi} DPI</dd>
                  </div>
                  <div className="flex justify-between gap-2">
                    <dt className="text-neutral-600">Output</dt>
                    <dd>
                      {preset.outputWidthPixels} × {preset.outputHeightPixels} px
                    </dd>
                  </div>
                </dl>
                <p className="mt-3 border-t border-neutral-300 pt-3 text-xs leading-5 text-neutral-600">
                  The crop uses {sourceWidth} × {sourceHeight} oriented source pixels.
                  Low-resolution crops are rejected by the backend.
                </p>
              </div>
              <div className="panel-soft space-y-3 p-4">
                <h3 className="font-semibold text-neutral-900">Local background removal</h3>
                <p className="text-xs leading-5 text-neutral-600">
                  {isCloudApiConfigured()
                    ? 'Runs on the configured backend with its installed model. Review the result; edge'
                    : 'Runs on this computer with a locally installed model. Review the result; edge'}
                  quality can vary by photo.
                </p>
                <label className="flex items-center justify-between gap-3 text-sm text-neutral-600">
                  Background color
                  <input
                    aria-label="Replacement background color"
                    className="h-10 w-14 cursor-pointer rounded border border-neutral-400 bg-neutral-100 p-1"
                    onChange={(event) => updateBackgroundColor(event.currentTarget.value)}
                    type="color"
                    value={backgroundColor}
                  />
                </label>
                <button
                  className="btn-secondary w-full"
                  disabled={busy !== null || !croppedBlob}
                  onClick={() => void renderBackground()}
                  type="button"
                >
                  {busy === 'background'
                    ? 'Removing background…'
                    : backgroundBlob
                      ? 'Reprocess background'
                      : 'Remove background'}
                </button>
                {!croppedBlob && (
                  <p className="text-xs text-neutral-500">Create and review a crop first.</p>
                )}
              </div>
              {detection?.warnings.map((warning) => (
                <p
                  className="rounded-lg border border-amber-400/25 bg-amber-400/10 p-3 text-xs leading-5 text-amber-900"
                  key={warning}
                >
                  {warningText(warning)}
                </p>
              ))}
              {detection?.detections.map((face, index) => (
                <p className="text-xs text-neutral-600" key={`confidence-${index}`}>
                  Face {index + 1}: {Math.round(face.confidence * 100)}% confidence
                </p>
              ))}
              {cropResolutionIsLow && (
                <p
                  className="rounded-lg border border-amber-400/25 bg-amber-400/10 p-3 text-xs leading-5 text-amber-900"
                  role="status"
                >
                  The selected crop is below {preset.outputWidthPixels} ×{' '}
                  {preset.outputHeightPixels} px. Choose a higher-resolution image or enlarge the
                  crop frame.
                </p>
              )}
              <button
                className="btn-primary w-full"
                disabled={
                  busy !== null ||
                  crop.width < preset.outputWidthPixels ||
                  crop.height < preset.outputHeightPixels
                }
                onClick={() => void startAutomaticProcessing('MANUAL')}
                type="button"
              >
                {busy === 'auto' ? 'Processing…' : 'Use crop and continue'}
              </button>
              <button
                className="btn-secondary w-full"
                disabled={busy !== null || !canAutoCrop}
                onClick={() => void startAutomaticProcessing('AUTO')}
                type="button"
              >
                Continue with automatic crop
              </button>
              {!detection && (
                <p className="text-xs leading-5 text-neutral-500">
                  Manual crop is available if automatic detection cannot frame this image reliably.
                </p>
              )}
            </aside>
          </div>
        </section>
      )}

      {step === 3 && croppedBlob && backgroundUrl && backgroundBlob && (
        <section aria-labelledby="background-result-heading" className="panel workspace-card">
          <p className="eyebrow">Background review</p>
          <h2 id="background-result-heading" className="mt-1 text-lg font-bold text-neutral-900">
            Review local result
          </h2>
          <p className="mt-1 text-sm text-neutral-600">
            The original crop is retained. Choose which version to use on the A4 sheet.
          </p>
          <div className="mt-5 grid gap-4 sm:grid-cols-2">
            <figure className="panel-soft flex flex-col items-center gap-2 p-4">
              <img
                alt="Original passport crop"
                className="max-h-80 w-auto border border-neutral-400 bg-white"
                src={cropUrl}
              />
              <figcaption className="text-sm text-neutral-600">Original crop</figcaption>
              <button
                aria-pressed={!useBackgroundResult}
                className="btn-secondary"
                onClick={() => setUseBackgroundResult(false)}
                type="button"
              >
                Use original
              </button>
            </figure>
            <figure className="panel-soft flex flex-col items-center gap-2 p-4">
              <img
                alt="Passport crop with locally replaced background"
                className="max-h-80 w-auto border border-neutral-400 bg-white"
                src={backgroundUrl}
              />
              <figcaption className="text-sm text-neutral-600">Replacement preview</figcaption>
              <button
                aria-pressed={useBackgroundResult}
                className="btn-primary"
                onClick={() => setUseBackgroundResult(true)}
                type="button"
              >
                Accept result
              </button>
            </figure>
          </div>
          <p aria-live="polite" className="mt-3 text-sm text-neutral-700">
            {useBackgroundResult
              ? 'Background result selected for the A4 sheet.'
              : 'Original crop selected for the A4 sheet.'}
          </p>
        </section>
      )}

      {step === 3 && croppedBlob && cropUrl && (
        <section aria-labelledby="layout-heading" className="panel workspace-card">
          <div>
            <p className="eyebrow">Step 3 · Final result</p>
            <h2 id="layout-heading" className="mt-1 text-lg font-bold text-neutral-900">
              Your passport photos are ready
            </h2>
            <p className="mt-1 text-sm text-neutral-600">
              The generated A4 preview below is the actual backend output. Review the portrait and print scale before use.
            </p>
          </div>
          <div className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-neutral-300 bg-neutral-100 p-4">
            <div>
              <p className="font-semibold text-neutral-900">Processing complete</p>
              <p className="mt-1 text-sm text-neutral-600">
                {quantity} photos · {preset.widthMillimeters} × {preset.heightMillimeters} mm · {preset.dpi} DPI · A4 210 × 297 mm · background {backgroundColor.toUpperCase()}
              </p>
            </div>
            <div className="flex flex-wrap gap-2">
                <a className="btn-secondary" download="oc-work-done-passport-photo.png" href={backgroundUrl || cropUrl}>Download individual photo</a>
              <button className="btn-secondary" onClick={() => {
                setManualEditing(true);
                setWorkflowState('NEEDS_USER_INPUT');
              }} type="button">Adjust crop</button>
              <button className="btn-quiet" onClick={clearImage} type="button">Start again</button>
            </div>
          </div>
          <div className="mt-5 grid gap-5 lg:grid-cols-[minmax(0,1fr)_300px]">
            <div className="space-y-4">
              <div className="sheet-preview-stage panel-soft flex min-h-72 items-center justify-center p-5">
                {sheetUrl ? (
                  <img
                    alt="Generated A4 photo sheet preview"
                    className="max-h-[620px] max-w-full border border-neutral-400 bg-white shadow-lg"
                    src={sheetUrl}
                  />
                ) : (
                  <div className="flex aspect-[210/297] max-h-[430px] w-full max-w-[305px] flex-col border border-neutral-500 bg-white text-neutral-900 shadow-lg">
                    <div
                      aria-hidden="true"
                      className="flex w-full flex-col"
                      style={{
                        gap: `${Math.max(1, layout.verticalSpacingMm * 1.2)}px`,
                        paddingInline: `${(layout.minimumSideMarginMm / layout.paperWidthMm) * 100}%`,
                        paddingTop: `${(layout.topMarginMm / layout.paperWidthMm) * 100}%`,
                      }}
                    >
                      {previewRows.map((row) => (
                        <div
                          className="flex w-full justify-start"
                          key={row[0]}
                          style={{ gap: `${Math.max(1, layout.horizontalSpacingMm * 1.2)}px` }}
                        >
                          {row.map((index) => (
                            <img
                              alt=""
                              className="h-auto border border-neutral-300"
                              key={index}
                              src={cropUrl}
                              style={{
                                width: `${(layout.photoWidthMm / layout.paperWidthMm) * 100}%`,
                              }}
                            />
                          ))}
                        </div>
                      ))}
                    </div>
                  </div>
                )}
              </div>
              <p className="text-center text-xs text-neutral-500">
                {sheetUrl
                  ? 'Generated PNG preview from the local backend.'
                  : 'Approximate placement preview. Generate the sheet to confirm server validation and rendering.'}
              </p>
            </div>
            <div className="space-y-4">
              <div className="panel-soft space-y-4 p-4">
                <h3 className="font-semibold text-neutral-900">Sheet settings</h3>
                <label className="flex items-center justify-between gap-3 text-sm text-neutral-600">
                  Background color
                  <input aria-label="Final background color" className="h-10 w-14 cursor-pointer rounded border border-neutral-400 bg-neutral-100 p-1" onChange={(event) => updateBackgroundColor(event.currentTarget.value)} type="color" value={backgroundColor} />
                </label>
                <button className="btn-secondary w-full" onClick={() => void startAutomaticProcessing('AUTO')} type="button">Reprocess photo and A4 with this color</button>
                {!backgroundUrl && <p className="text-xs leading-5 text-neutral-600">The selected color will be applied after reprocessing. The individual download currently uses the confirmed crop.</p>}
                <label className="block text-sm text-neutral-600">
                  Number of photos{' '}
                  <input
                    className="field mt-1"
                    max={Math.min(25, capacity.total)}
                    min={1}
                    onChange={(event) => updateQuantity(event.currentTarget.valueAsNumber)}
                    type="number"
                    value={quantity}
                  />
                </label>
                <label className="block text-sm text-neutral-600">
                  Photos per row{' '}
                  <input
                    className="field mt-1"
                    max={Math.max(1, capacity.columns)}
                    min={1}
                    onChange={(event) =>
                      updateLayout('photosPerRow', event.currentTarget.valueAsNumber)
                    }
                    type="number"
                    value={layout.photosPerRow}
                  />
                </label>
                <div className="grid grid-cols-2 gap-3">
                  <label className="text-sm text-neutral-600">
                    Horizontal gap (mm)
                    <input
                      className="field mt-1"
                      min={0}
                      onChange={(event) =>
                        updateLayout('horizontalSpacingMm', event.currentTarget.valueAsNumber)
                      }
                      step={0.5}
                      type="number"
                      value={layout.horizontalSpacingMm}
                    />
                  </label>
                  <label className="text-sm text-neutral-600">
                    Vertical gap (mm)
                    <input
                      className="field mt-1"
                      min={0}
                      onChange={(event) =>
                        updateLayout('verticalSpacingMm', event.currentTarget.valueAsNumber)
                      }
                      step={0.5}
                      type="number"
                      value={layout.verticalSpacingMm}
                    />
                  </label>
                </div>
                <label className="block text-sm text-neutral-600">
                  Top margin (mm)
                  <input
                    className="field mt-1"
                    min={0}
                    onChange={(event) =>
                      updateLayout('topMarginMm', event.currentTarget.valueAsNumber)
                    }
                    step={0.5}
                    type="number"
                    value={layout.topMarginMm}
                  />
                </label>
                <div className="rounded-lg border border-neutral-300 bg-neutral-100 p-3 text-sm">
                  <p className="font-semibold text-neutral-700">A4 capacity</p>
                  <p className="mt-1 text-neutral-600">
                    {layoutValuesValid
                      ? `${capacity.configuredColumns} columns × ${capacity.rows} rows = ${capacity.total} photos`
                      : 'Enter valid layout measurements to calculate capacity.'}
                  </p>
                  <p className="mt-1 text-xs text-neutral-500">
                    Default sheet uses 5 columns, 5 rows, 3 mm gaps, and 10 mm top and bottom
                    margins.
                  </p>
                </div>
                {quantityExceedsCapacity && (
                  <p className="text-sm leading-5 text-amber-900" role="alert">
                    The selected quantity or row width exceeds the current sheet capacity.
                  </p>
                )}
                {!layoutValuesValid && (
                  <p className="text-sm leading-5 text-amber-900" role="alert">
                    Enter a valid number in every layout setting.
                  </p>
                )}
                {!Number.isInteger(quantity) && (
                  <p className="text-sm leading-5 text-amber-900" role="alert">
                    Enter a whole number of photos.
                  </p>
                )}
                {layoutWarning && (
                  <p className="text-sm leading-5 text-amber-900" role="alert">
                    {layoutWarning}
                  </p>
                )}
                <button
                  className="btn-primary w-full"
                  disabled={
                    busy !== null ||
                    !layoutValuesValid ||
                    !Number.isInteger(quantity) ||
                    quantity < 1 ||
                    quantity > Math.min(25, capacity.total) ||
                    layout.photosPerRow > capacity.columns
                  }
                  onClick={() => void renderSheet()}
                  type="button"
                >
                  {busy === 'layout' ? 'Building A4 preview…' : 'Generate A4 preview'}
                </button>
              </div>
              {sheetUrl && (
                <div className="grid gap-2">
                  <a className="btn-secondary w-full" download="oc-work-done-a4-sheet.png" href={sheetUrl}>
                    Download A4 PNG
                  </a>
                  {pdfUrl && (
                    <>
                      <a className="btn-primary w-full" download="oc-work-done-a4-sheet.pdf" href={pdfUrl}>
                        Download print-ready A4 PDF
                      </a>
                      <button className="btn-secondary w-full" onClick={printSheet} type="button">
                        Print A4 sheet
                      </button>
                    </>
                  )}
                </div>
              )}
            </div>
          </div>
        </section>
      )}

      <p className="text-center text-xs leading-5 text-neutral-500">
        {isCloudApiConfigured()
          ? 'Cloud processing sends photos to the configured backend after consent. Review framing and background edges before downloading.'
          : 'Photos stay on this device. Review the crop and background edges before downloading.'}
      </p>
      <CloudProcessingConsentDialog
        hasConsent={cloudConsentGranted}
        onAccept={acceptRemoteProcessingConsent}
        onClose={() => setCloudConsentDialogOpen(false)}
        onRevoke={revokeRemoteProcessingConsent}
        open={cloudConsentDialogOpen}
      />
    </section>
  );
}
