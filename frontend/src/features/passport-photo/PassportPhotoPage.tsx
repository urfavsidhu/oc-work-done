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
  removePhotoBackground,
} from '../../api/client';
import type {
  AutoProcessJobStatus,
  FaceDetectionResponse,
  LayoutRequest,
  ManualCrop,
  PhotoPreset,
} from '../../api/types';
import { CropEditor } from './CropEditor';
import {
  areImageDimensionsSupported,
  getSheetCapacity,
  hasValidLayoutSettings,
  initialCrop,
  isSupportedImage,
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

const PROCESSING_STAGE_LABELS: Record<string, string> = {
  VALIDATE_UPLOAD: 'Validate uploaded image',
  NORMALIZE_ORIENTATION: 'Normalize image orientation',
  DETECT_FACE: 'Detect face position',
  CALCULATE_FRAMING: 'Calculate passport framing',
  CROP_PHOTO: 'Crop the photograph',
  REMOVE_BACKGROUND: 'Remove the original background',
  APPLY_BACKGROUND_COLOR: 'Apply selected background color',
  RENDER_PHOTO: 'Render the passport-size photo',
  ARRANGE_A4: 'Arrange photos on A4 sheet',
  PREPARE_PREVIEW: 'Prepare final preview and PDF',
};

type Step = 1 | 2 | 3;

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
  if (error.status === 403)
    return 'The API rejected this page origin. Check the configured development or production origin.';
  if (error.status === 413) return 'The upload is larger than the configured backend allows.';
  if (error.status === 422)
    return 'The request cannot fit the selected layout. Review the settings below.';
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
  const [manualEditing, setManualEditing] = useState(false);
  const [busy, setBusy] = useState<'file' | 'auto' | 'detect' | 'crop' | 'layout' | 'background' | null>(
    null,
  );
  const [dragActive, setDragActive] = useState(false);
  const [step, setStep] = useState<Step>(1);
  const [layout, setLayout] = useState(DEFAULT_LAYOUT);
  const [quantity, setQuantity] = useState(25);
  const [layoutWarning, setLayoutWarning] = useState('');
  const [cloudConsentVersion, setCloudConsentVersion] = useState(0);
  const inputRef = useRef<HTMLInputElement>(null);
  const layoutController = useRef<AbortController | null>(null);
  const backgroundController = useRef<AbortController | null>(null);
  const autoController = useRef<AbortController | null>(null);
  const requestVersion = useRef(0);

  useEffect(() => {
    const controller = new AbortController();
    getPresets(controller.signal)
      .then((presets) => {
        setPresets(presets);
        const defaultPreset = presets.find((item) => item.id === DEFAULT_PRESET.id);
        if (defaultPreset) setPreset(defaultPreset);
      })
      .catch((error: unknown) => {
        if (!(error instanceof DOMException && error.name === 'AbortError')) {
          setPresetError(
            'The backend preset list could not be loaded. The documented 35 × 45 mm default is shown.',
          );
        }
      });
    return () => controller.abort();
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
  const previewRows = Array.from(
    { length: Math.ceil(previewPhotoCount / previewColumns) },
    (_, row) =>
      Array.from(
        { length: Math.min(previewColumns, previewPhotoCount - row * previewColumns) },
        (_item, column) => row * previewColumns + column,
      ),
  );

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
    setProcessingJob(null);
    setManualEditing(false);
    setLayoutWarning('');
    setStep(1);
  }

  async function acceptFile(nextFile: File | undefined) {
    if (!nextFile) return;
    invalidateDerivedState();
    const version = requestVersion.current;
    setBusy('file');
    setFileError('');
    const maximumFileMiB = isCloudApiConfigured() ? 8 : 20;
    if (nextFile.size > maximumFileMiB * 1024 * 1024) {
      setFileError(`The image must be ${maximumFileMiB} MiB or smaller for this backend.`);
      setBusy(null);
      return;
    }
    if (!isSupportedImage(nextFile)) {
      setFileError('Choose a JPEG or PNG image.');
      setBusy(null);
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
        return;
      }
      const url = URL.createObjectURL(nextFile);
      setFile(nextFile);
      setSourceUrl(url);
      setSourceWidth(dimensions.width);
      setSourceHeight(dimensions.height);
      setCrop(initialCrop(dimensions.width, dimensions.height, aspectRatio));
      setManualEditing(false);
      setStep(1);
      setBusy(null);
      if (apiMode === 'misconfigured') {
        setProcessingError('The API address is not configured correctly. Set VITE_API_BASE_URL to the local API for development or the HTTPS Render API for production. The photo has not been sent.');
      }
    } catch {
      if (version !== requestVersion.current) return;
      setFileError('This image could not be decoded. Try another JPEG or PNG.');
      setBusy(null);
    }
  }

  async function startAutomaticProcessing(mode: 'AUTO' | 'MANUAL' = 'AUTO') {
    if (!file || busy !== null) return;
    if (apiMode === 'misconfigured') {
      setProcessingError('The API address is not configured correctly. Set VITE_API_BASE_URL before processing. The photo has not been sent.');
      return;
    }
    if (isCloudApiConfigured() && !hasCloudPhotoConsent()) {
      setProcessingError('Confirm cloud processing below before sending this photo to the remote backend.');
      return;
    }
    if (mode === 'MANUAL' && !crop) {
      setProcessingError('Adjust the crop rectangle before continuing.');
      return;
    }
    if (!Number.isInteger(quantity) || quantity < 1 || quantity > 25 || quantity > capacity.total) {
      setProcessingError('Choose a whole number of copies that fits the A4 sheet (1–25).');
      return;
    }
    const version = requestVersion.current;
    const controller = clearController(autoController);
    setBusy('auto');
    setProcessingError('');
    setProcessingJob(null);
    setDetection(null);
    setStep(2);
    try {
      const result = await autoProcessPhoto(file, {
        quantity,
        backgroundColor,
        presetId: preset.id,
        mode,
        ...(mode === 'AUTO' && selectedFace !== null ? { selectedFaceIndex: selectedFace } : {}),
        ...(mode === 'MANUAL' && crop ? { manualCrop: {
          x: Math.round(crop.x), y: Math.round(crop.y),
          width: Math.round(crop.width), height: Math.round(crop.height),
        } } : {}),
        layout: { ...layout, photoWidthMm: preset.widthMillimeters,
          photoHeightMm: preset.heightMillimeters, dpi: preset.dpi },
      }, controller.signal, setProcessingJob);
      if (version !== requestVersion.current) return;
      setCroppedBlob(result.crop);
      setCropUrl(URL.createObjectURL(result.crop));
      setBackgroundBlob(result.photo);
      setBackgroundUrl(URL.createObjectURL(result.photo));
      setUseBackgroundResult(true);
      setSheetUrl(URL.createObjectURL(result.sheet));
      setPdfUrl(URL.createObjectURL(result.pdf));
      setStep(3);
    } catch (error) {
      if (controller.signal.aborted || version !== requestVersion.current) return;
      setProcessingError(apiMessage(error));
      const response = errorDetections(error);
      if (response) {
        setDetection(response);
        if (response.detections.length === 1) setSelectedFace(0);
        setManualEditing(true);
      }
      setStep(1);
    } finally {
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
      setStep(3);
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
        {(['Add photo', 'Review crop', 'A4 preview'] as const).map((label, index) => (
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

      {presetError && (
        <p className="panel-soft p-3 text-sm text-amber-900" role="status">
          {presetError}
        </p>
      )}
      {busy && (
        <div
          className="panel-soft flex flex-wrap items-center justify-between gap-3 p-3"
          role="status"
        >
          <p aria-live="polite" className="text-sm text-neutral-600">
            {busy === 'file'
              ? 'Reading image and orientation…'
              : busy === 'auto'
                ? isCloudApiConfigured()
                  ? 'Sending the consented photo to the backend and preparing the A4 result…'
                  : 'Finding a face, preparing the photo, and building the A4 sheet locally…'
              : busy === 'detect'
                ? 'Checking the image for faces…'
                : busy === 'crop'
                  ? 'Rendering your photo locally…'
                  : busy === 'background'
                    ? 'Removing the background locally…'
                    : 'Building the A4 sheet locally…'}
          </p>
          <button className="btn-quiet" onClick={cancelRequest} type="button">
            Cancel request
          </button>
        </div>
      )}
      {busy === 'auto' && processingJob && (
        <section aria-label="Automatic processing progress" className="panel-soft space-y-3 p-4" aria-live="polite">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-semibold text-neutral-900">Preparing your passport photos</h2>
            <span className="text-sm text-neutral-600">
              {processingJob.steps.filter((item) => item.status === 'COMPLETED').length} / {processingJob.steps.length} stages complete
            </span>
          </div>
          <div
            className="h-2 overflow-hidden rounded-full bg-neutral-200"
            role="progressbar"
            aria-label="Completed backend processing stages"
            aria-valuemin={0}
            aria-valuemax={processingJob.steps.length}
            aria-valuenow={processingJob.steps.filter((item) => item.status === 'COMPLETED').length}
          >
            <div
              className="h-full rounded-full bg-neutral-900 transition-[width] duration-300 motion-reduce:transition-none"
              style={{ width: `${(processingJob.steps.filter((item) => item.status === 'COMPLETED').length / processingJob.steps.length) * 100}%` }}
            />
          </div>
          <ol className="grid gap-2 sm:grid-cols-2">
            {processingJob.steps.map((item) => (
              <li className="flex items-center gap-2 text-sm" key={item.code}>
                <span aria-hidden="true" className={`inline-grid size-5 shrink-0 place-items-center rounded-full text-xs ${
                  item.status === 'COMPLETED' ? 'bg-neutral-900 text-white' :
                    item.status === 'RUNNING' ? 'border-2 border-neutral-900 border-t-transparent animate-spin motion-reduce:animate-none' :
                      item.status === 'FAILED' ? 'bg-rose-100 text-rose-800' :
                        item.status === 'SKIPPED' ? 'bg-neutral-200 text-neutral-500' : 'border border-neutral-300 text-neutral-400'
                }`}>{item.status === 'COMPLETED' ? '✓' : item.status === 'FAILED' ? '!' : item.status === 'SKIPPED' ? '–' : ''}</span>
                <span className={item.status === 'RUNNING' ? 'font-semibold text-neutral-900' : 'text-neutral-600'}>
                  {PROCESSING_STAGE_LABELS[item.code] ?? item.code}
                </span>
              </li>
            ))}
          </ol>
        </section>
      )}
      {processingError && (
        <div
          className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900"
          role="alert"
        >
          <p className="font-semibold">Processing needs your attention</p>
          <p className="mt-1 leading-6">{processingError}</p>
        </div>
      )}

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
        {!file ? (
          <>
            {apiMode === 'cloud' && (
              <p className="mt-4 rounded-lg border border-amber-300 bg-amber-50 p-3 text-sm leading-6 text-amber-950">
                Cloud mode is configured. Your photo stays in this browser until you explicitly confirm sending it to the remote backend. Do not continue if you want local-only processing.
              </p>
            )}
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
                    ? 'After consent, the photo is processed by the configured remote backend and is not intentionally persisted by the application.'
                    : 'Your original file is not saved by the app.'}
                </p>
              </div>
              <label className="grid gap-1 text-sm text-neutral-700">
                Photo size
                <select className="field" onChange={(event) => {
                  const selected = presets.find((item) => item.id === event.target.value) ?? DEFAULT_PRESET;
                  setPreset(selected);
                  setCrop(initialCrop(sourceWidth, sourceHeight, selected.aspectRatio));
                  setSheetUrl('');
                  setPdfUrl('');
                }} value={preset.id} disabled={busy !== null}>
                  {presets.map((item) => <option key={item.id} value={item.id}>{item.displayName} · {item.dpi} DPI</option>)}
                </select>
              </label>
              <div className="grid grid-cols-2 gap-3">
                <label className="grid gap-1 text-sm text-neutral-700">
                  Background color
                  <input aria-label="Background color" className="field h-10 p-1" disabled={busy !== null} onChange={(event) => updateBackgroundColor(event.currentTarget.value)} type="color" value={backgroundColor} />
                </label>
                <label className="grid gap-1 text-sm text-neutral-700">
                  Copies on A4
                  <input className="field" disabled={busy !== null} max="25" min="1" onChange={(event) => updateQuantity(event.currentTarget.valueAsNumber)} type="number" value={quantity} />
                </label>
              </div>
              <div className="flex flex-wrap gap-2">
                <button
                  className="btn-primary"
                  disabled={busy !== null}
                  onClick={() => void startAutomaticProcessing()}
                  type="button"
                >
                  {busy === 'auto' ? 'Processing…' : 'Generate passport photos'}
                </button>
                <button className="btn-secondary" disabled={busy !== null} onClick={() => setManualEditing((value) => !value)} type="button">
                  {manualEditing ? 'Hide crop adjustment' : 'Adjust crop manually'}
                </button>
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
        {file && isCloudApiConfigured() && !hasCloudPhotoConsent() && (
          <div className="mt-4 rounded-xl border border-amber-300 bg-amber-50 p-4 text-sm text-amber-950" key={cloudConsentVersion}>
            <h3 className="font-semibold">Confirm remote photo processing</h3>
            <p className="mt-1 leading-6">This image will be sent over HTTPS to the configured Render backend for detection and processing. The service does not intentionally save photos, but request processing and temporary memory are remote. Continue only if you consent.</p>
            <button className="btn-primary mt-3" disabled={busy !== null} onClick={() => {
              grantCloudPhotoConsent();
              setCloudConsentVersion((value) => value + 1);
              void startAutomaticProcessing(manualEditing ? 'MANUAL' : 'AUTO');
            }} type="button">I consent and {manualEditing ? 'continue with manual crop' : 'process this photo'}</button>
          </div>
        )}
        {fileError && (
          <p className="mt-3 text-sm text-rose-200" role="alert">
            {fileError}
          </p>
        )}
      </section>

      {file && crop && manualEditing && (
        <section aria-labelledby="crop-heading" className="panel workspace-card">
          <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
            <div>
              <p className="eyebrow">Step 2 · Crop editor</p>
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
                  setStep(2);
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
                  setStep(2);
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
          {cropUrl && croppedBlob && (
            <div className="mt-6 rounded-xl border border-emerald-400/25 bg-emerald-400/5 p-4 sm:p-5">
              <div className="flex flex-col gap-4 sm:flex-row sm:items-center">
                <img
                  alt="Rendered passport photo crop preview"
                  className="h-[160px] w-[124px] rounded-md border border-neutral-400 bg-white object-contain"
                  src={cropUrl}
                />
                <div className="flex-1">
                  <p className="font-semibold text-emerald-100">Crop preview ready</p>
                  <p className="mt-1 text-sm text-neutral-600">
                    {preset.outputWidthPixels} × {preset.outputHeightPixels} pixels. Review the
                    face, chin, and framing before continuing.
                  </p>
                  <p className="mt-2 text-xs text-neutral-500">Background has not been changed.</p>
                </div>
                <button
                  className="btn-primary"
                  disabled={busy !== null}
                  onClick={() => setStep(3)}
                  type="button"
                >
                  Use this crop
                </button>
              </div>
            </div>
          )}
        </section>
      )}

      {croppedBlob && backgroundUrl && backgroundBlob && (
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

      {croppedBlob && cropUrl && (
        <section aria-labelledby="layout-heading" className="panel workspace-card">
          <div>
            <p className="eyebrow">Step 3 · A4 sheet</p>
            <h2 id="layout-heading" className="mt-1 text-lg font-bold text-neutral-900">
              Arrange your photos
            </h2>
            <p className="mt-1 text-sm text-neutral-600">
              The backend places each photo at its configured size without stretching.
            </p>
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
                          className="flex w-full justify-center"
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
                <label className="block text-sm text-neutral-600">
                  Number of photos{' '}
                  <input
                    className="field mt-1"
                    max={Math.min(25, capacity.total)}
                    min={1}
                    onChange={(event) => setQuantity(event.currentTarget.valueAsNumber)}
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
    </section>
  );
}
