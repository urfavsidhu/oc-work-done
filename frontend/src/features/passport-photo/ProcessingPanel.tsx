import type { AutoProcessJobStatus, ProcessingStepStatus } from '../../api/types';
import type { PassportWorkflowState } from './workflow';

const STAGE_LABELS: Record<string, string> = {
  VALIDATE_UPLOAD: 'Validating photograph',
  NORMALIZE_ORIENTATION: 'Normalizing image orientation',
  DETECT_FACE: 'Detecting face position',
  ANALYZE_HEAD_ORIENTATION: 'Checking head alignment',
  STRAIGHTEN_PHOTO: 'Straightening photograph',
  CALCULATE_FRAMING: 'Calculating passport photo framing',
  CROP_PHOTO: 'Cropping photograph',
  REMOVE_BACKGROUND: 'Removing original background',
  APPLY_BACKGROUND_COLOR: 'Applying selected background color',
  RENDER_PHOTO: 'Generating high-resolution passport photo',
  ARRANGE_A4: 'Arranging photographs on A4',
  PREPARE_PREVIEW: 'Preparing final preview',
};

type ConnectionState = 'CONNECTING' | 'WAITING' | 'CONNECTED' | 'FAILED';

interface ProcessingPanelProps {
  fileName: string;
  thumbnailUrl: string;
  workflowState: PassportWorkflowState;
  connectionState: ConnectionState;
  job: AutoProcessJobStatus | null;
  error: string;
  errorCode: string;
  onCancel: () => void;
  onRetry: () => void;
  onManualCrop: () => void;
  onStartOver: () => void;
}

function statusForConnection(state: ConnectionState): ProcessingStepStatus['status'] {
  if (state === 'CONNECTING' || state === 'WAITING') return 'RUNNING';
  if (state === 'CONNECTED') return 'COMPLETED';
  return 'FAILED';
}

function StageMark({ status }: { status: ProcessingStepStatus['status'] }) {
  return (
    <span aria-hidden="true" className={`processing-stage-mark processing-stage-mark-${status.toLowerCase()}`}>
      {status === 'COMPLETED' ? '✓' : status === 'FAILED' ? '!' : status === 'SKIPPED' ? '–' : null}
    </span>
  );
}

function PhotoFramingGuide({ tilted }: { tilted: boolean }) {
  return (
    <div className="mt-4 rounded-xl border border-neutral-200 bg-neutral-50 p-4" aria-label={tilted ? 'Illustration of an upright portrait' : 'Illustration of portrait framing'}>
      <svg aria-hidden="true" className="mx-auto h-28 w-full max-w-xs" viewBox="0 0 260 112" fill="none">
        <rect x="2" y="2" width="256" height="108" rx="12" fill="white" stroke="#d4d4d4" />
        <rect x="90" y="10" width="80" height="92" rx="5" stroke="#2563eb" strokeWidth="2" strokeDasharray="5 4" />
        {tilted ? <g transform="rotate(-9 130 50)"><ellipse cx="130" cy="43" rx="20" ry="25" fill="#e5e5e5" stroke="#404040" strokeWidth="2" /><path d="M97 98c4-21 17-31 33-31s29 10 33 31" fill="#e5e5e5" stroke="#404040" strokeWidth="2" /></g> : <><ellipse cx="130" cy="43" rx="20" ry="25" fill="#e5e5e5" stroke="#404040" strokeWidth="2" /><path d="M97 98c4-21 17-31 33-31s29 10 33 31" fill="#e5e5e5" stroke="#404040" strokeWidth="2" /></>}
        <path d="M112 42h8m20 0h8" stroke="#404040" strokeWidth="2" strokeLinecap="round" />
      </svg>
      <p className="mt-2 text-center text-xs text-neutral-600">Keep the full head, chin, and shoulders inside the photo area.</p>
    </div>
  );
}

export function ProcessingPanel({
  fileName,
  thumbnailUrl,
  workflowState,
  connectionState,
  job,
  error,
  errorCode,
  onCancel,
  onRetry,
  onManualCrop,
  onStartOver,
}: ProcessingPanelProps) {
  const backendSteps = new Map((job?.steps ?? []).map((item) => [item.code, item]));
  const stages: ProcessingStepStatus[] = [
    { code: 'CONNECTING', status: statusForConnection(connectionState), errorCode: null },
    ...Object.keys(STAGE_LABELS).map((code) => backendSteps.get(code) ?? {
      code,
      status: 'PENDING' as const,
      errorCode: null,
    }),
  ];
  const visibleStages = stages.filter((item) => item.code !== 'STRAIGHTEN_PHOTO' || !['PENDING', 'SKIPPED'].includes(item.status));
  const confirmedStages = visibleStages.filter((item) => item.status === 'COMPLETED').length;
  const isWaitingForServer = connectionState === 'CONNECTING' || connectionState === 'WAITING';
  const isActive = workflowState === 'CONNECTING' || workflowState === 'PROCESSING';
  const canAdjustCrop = [
    'NO_FACE_DETECTED', 'NO_FACE', 'MULTIPLE_FACES', 'MULTIPLE_FACES_REQUIRE_SELECTION',
    'LOW_DETECTION_CONFIDENCE', 'MODEL_UNAVAILABLE', 'FACE_TOO_SMALL',
    'INSUFFICIENT_SOURCE_RESOLUTION', 'LOW_IMAGE_RESOLUTION', 'FACE_NEAR_IMAGE_BOUNDARY',
    'INSUFFICIENT_FRAMING', 'LOW_LANDMARK_CONFIDENCE', 'INVALID_CROP_REGION',
  ].includes(errorCode);
  const isConnectionFailure = connectionState === 'FAILED';
  const isTiltFailure = errorCode === 'EXCESSIVE_HEAD_TILT' || errorCode === 'UNSUITABLE_HEAD_POSE';
  const isFramingFailure = ['INSUFFICIENT_FRAMING', 'FACE_NEAR_IMAGE_BOUNDARY', 'LOW_LANDMARK_CONFIDENCE'].includes(errorCode);
  const isDeterministicPhotoFailure = isTiltFailure || isFramingFailure || ['NO_FACE_DETECTED', 'MULTIPLE_FACES_DETECTED', 'LOW_IMAGE_RESOLUTION', 'LOW_DETECTION_CONFIDENCE', 'FACE_TOO_SMALL'].includes(errorCode);
  const errorTitle = isConnectionFailure ? 'The local processing service is unavailable'
    : isTiltFailure ? 'This portrait could not be straightened'
      : isFramingFailure ? 'The portrait needs more room'
        : errorCode === 'NO_FACE_DETECTED' ? 'We could not find a face'
          : errorCode === 'MULTIPLE_FACES_DETECTED' ? 'More than one face was found'
            : errorCode === 'LOW_IMAGE_RESOLUTION' ? 'This image is too small'
              : 'The photo could not be processed';

  return (
    <section aria-labelledby="processing-heading" className="panel workspace-card processing-panel" aria-live="polite">
      <div className="processing-panel-heading">
        <span aria-hidden="true" className={`processing-orbit ${isActive ? 'processing-orbit-active' : ''}`}>
          <span />
        </span>
        <div className="min-w-0 flex-1">
          <p className="eyebrow">Step 2 · Processing</p>
          <h2 id="processing-heading" className="mt-1 text-xl font-semibold text-neutral-900">
            {connectionState === 'CONNECTING' && 'Connecting to the processing server…'}
            {connectionState === 'WAITING' && 'Waiting for the server to become ready…'}
            {connectionState === 'CONNECTED' && (error ? errorTitle : 'Server connected. Processing your photograph…')}
            {connectionState === 'FAILED' && 'Unable to connect. Please retry.'}
          </h2>
          <p className="mt-1 truncate text-sm text-neutral-600">{fileName}</p>
        </div>
        <img alt="Selected photograph thumbnail" className="processing-thumbnail" src={thumbnailUrl} />
      </div>

      {isWaitingForServer ? (
        <div className="processing-indeterminate" role="status">
          <span />
        </div>
      ) : (
        <div className="processing-progress-track" role="progressbar" aria-label="Confirmed processing stages"
          aria-valuemin={0} aria-valuemax={stages.length} aria-valuenow={confirmedStages}>
          <span style={{ width: `${(confirmedStages / stages.length) * 100}%` }} />
        </div>
      )}

      <ol aria-label="Photograph processing stages" className="processing-timeline">
        {visibleStages.map((item) => (
          <li className={`processing-timeline-item processing-timeline-${item.status.toLowerCase()}`} key={item.code}>
            <StageMark status={item.status} />
            <span>{item.code === 'CONNECTING' ? 'Connecting to backend' : STAGE_LABELS[item.code] ?? item.code}</span>
            {item.status === 'RUNNING' && <span className="processing-live-label">{connectionState === 'WAITING' && item.code === 'CONNECTING' ? 'Waiting for server' : 'In progress'}</span>}
          </li>
        ))}
      </ol>

      {error && (
        <div className="processing-error" role="alert">
          <p className="font-semibold">{errorTitle}</p>
          <p className="mt-1 leading-6">{error}</p>
          {isTiltFailure && <PhotoFramingGuide tilted />}
          {isFramingFailure && <PhotoFramingGuide tilted={false} />}
        </div>
      )}

      <div className="processing-actions">
        {isActive ? (
          <button className="btn-secondary" onClick={onCancel} type="button">Cancel processing</button>
        ) : (
          <>
            {canAdjustCrop && <button className="btn-secondary" onClick={onManualCrop} type="button">Adjust crop manually</button>}
            {!isDeterministicPhotoFailure && <button className="btn-primary" onClick={onRetry} type="button">Retry processing</button>}
            <button className={isDeterministicPhotoFailure ? 'btn-primary' : 'btn-quiet'} onClick={onStartOver} type="button">Choose another photo</button>
          </>
        )}
      </div>
      <details className="processing-technical-details">
        <summary>Processing details</summary>
        <p>{job?.jobId ? `Job ${job.jobId}` : 'Waiting for the backend to accept a processing job.'}</p>
        {job?.message && <p>{job.message}</p>}
      </details>
    </section>
  );
}
