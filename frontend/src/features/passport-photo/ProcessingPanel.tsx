import type { AutoProcessJobStatus, ProcessingStepStatus } from '../../api/types';
import type { PassportWorkflowState } from './workflow';

const STAGE_LABELS: Record<string, string> = {
  VALIDATE_UPLOAD: 'Validating photograph',
  NORMALIZE_ORIENTATION: 'Normalizing image orientation',
  DETECT_FACE: 'Detecting face position',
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
  const confirmedStages = stages.filter((item) => item.status === 'COMPLETED').length;
  const isWaitingForServer = connectionState === 'CONNECTING' || connectionState === 'WAITING';
  const isActive = workflowState === 'CONNECTING' || workflowState === 'PROCESSING';
  const canAdjustCrop = [
    'NO_FACE_DETECTED', 'NO_FACE', 'MULTIPLE_FACES', 'MULTIPLE_FACES_REQUIRE_SELECTION',
    'LOW_DETECTION_CONFIDENCE', 'MODEL_UNAVAILABLE', 'FACE_TOO_SMALL',
    'INSUFFICIENT_SOURCE_RESOLUTION', 'FACE_NEAR_IMAGE_BOUNDARY', 'INVALID_CROP_REGION',
  ].includes(errorCode);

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
            {connectionState === 'CONNECTED' && (error ? 'Processing needs your attention.' : 'Server connected. Processing your photograph…')}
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
        {stages.map((item) => (
          <li className={`processing-timeline-item processing-timeline-${item.status.toLowerCase()}`} key={item.code}>
            <StageMark status={item.status} />
            <span>{item.code === 'CONNECTING' ? 'Connecting to backend' : STAGE_LABELS[item.code] ?? item.code}</span>
            {item.status === 'RUNNING' && <span className="processing-live-label">{connectionState === 'WAITING' && item.code === 'CONNECTING' ? 'Waiting for server' : 'In progress'}</span>}
          </li>
        ))}
      </ol>

      {error && (
        <div className="processing-error" role="alert">
          <p className="font-semibold">{connectionState === 'FAILED' ? 'Connection needs attention' : 'Processing needs your attention'}</p>
          <p className="mt-1 leading-6">{error}</p>
        </div>
      )}

      <div className="processing-actions">
        {isActive ? (
          <button className="btn-secondary" onClick={onCancel} type="button">Cancel processing</button>
        ) : (
          <>
            {canAdjustCrop && <button className="btn-secondary" onClick={onManualCrop} type="button">Adjust crop manually</button>}
            <button className="btn-primary" onClick={onRetry} type="button">Retry processing</button>
            <button className="btn-quiet" onClick={onStartOver} type="button">Choose another photo</button>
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
