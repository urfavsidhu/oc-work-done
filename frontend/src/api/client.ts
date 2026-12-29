import type {
  ApiErrorResponse,
  AutoProcessJobStatus,
  AutoProcessResult,
  CropFailureResponse,
  CropRequest,
  FaceDetectionResponse,
  HealthResponse,
  LayoutRequest,
  PhotoPreset,
  PresetListResponse,
  ToolListResponse,
} from './types';
import { isLoopbackApiBaseUrl, resolveApiBaseUrl } from './baseUrl';
import { hasCurrentRemotePhotoConsent, removeRemotePhotoConsent, saveRemotePhotoConsent } from './remotePhotoConsent';

let cloudPhotoConsent = hasCurrentRemotePhotoConsent();
let cloudPhotoConsentRevoked = false;

export function getApiMode(): 'local' | 'cloud' | 'misconfigured' {
  try {
    return isLoopbackApiBaseUrl(resolveApiBaseUrl(import.meta.env.VITE_API_BASE_URL, import.meta.env.PROD))
      ? 'local' : 'cloud';
  } catch {
    return 'misconfigured';
  }
}

export function isCloudApiConfigured(): boolean {
  return getApiMode() === 'cloud';
}

export function grantCloudPhotoConsent(): boolean {
  cloudPhotoConsentRevoked = false;
  cloudPhotoConsent = true;
  return saveRemotePhotoConsent();
}

export function revokeCloudPhotoConsent(): boolean {
  cloudPhotoConsent = false;
  cloudPhotoConsentRevoked = true;
  return removeRemotePhotoConsent();
}

export function hasCloudPhotoConsent(): boolean {
  return !cloudPhotoConsentRevoked && (cloudPhotoConsent || hasCurrentRemotePhotoConsent());
}

function assertPhotoConsent(): void {
  if (isCloudApiConfigured() && !cloudPhotoConsent) {
    throw new ApiClientError('Confirm that you want to send this photo to the configured cloud backend before processing.');
  }
}

function apiUrl(path: string): string {
  const apiBaseUrl = resolveApiBaseUrl(import.meta.env.VITE_API_BASE_URL, import.meta.env.PROD);
  let url: URL;
  try {
    url = new URL(`${apiBaseUrl}${path}`);
  } catch {
    throw new ApiClientError('The configured API address is invalid.');
  }
  if (
    !['http:', 'https:'].includes(url.protocol) ||
    url.username !== '' ||
    url.password !== '' ||
    (url.hostname.toLowerCase() !== 'localhost' && url.hostname !== '127.0.0.1' && url.hostname !== '[::1]' && url.hostname !== '::1' && url.protocol !== 'https:')
  ) {
    throw new ApiClientError('The configured API address is not safe for photo processing.');
  }
  return url.toString();
}

function errorMessage(error: ApiErrorResponse | null): string {
  return error?.detail ?? 'The configured backend returned an error.';
}

export class ApiClientError extends Error {
  constructor(
    message: string,
    readonly status?: number,
    readonly code?: string,
    readonly details?: ApiErrorResponse | CropFailureResponse,
  ) {
    super(message);
    this.name = 'ApiClientError';
  }
}

export type BackendConnectionState = 'CONNECTING' | 'WAITING' | 'CONNECTED' | 'FAILED';

const HEALTH_CACHE_TTL_MS = 60_000;
const HEALTH_ATTEMPT_TIMEOUT_MS = 25_000;
const HEALTH_RETRY_DELAYS_MS = [0, 3_000, 8_000] as const;
let backendReadyUntil = 0;
let backendReadinessPromise: Promise<void> | null = null;
let backendReadinessState: BackendConnectionState = 'CONNECTING';
const backendReadinessListeners = new Set<(state: BackendConnectionState) => void>();

function publishReadiness(state: BackendConnectionState): void {
  backendReadinessState = state;
  for (const listener of backendReadinessListeners) listener(state);
}

/** Warms the backend while the user reviews settings or selects a photo. Concurrent callers share one probe. */
export function prepareBackend(onConnection?: (state: BackendConnectionState) => void, signal?: AbortSignal): Promise<void> {
  if (signal?.aborted) return Promise.reject(new DOMException('Processing cancelled.', 'AbortError'));
  if (onConnection) {
    backendReadinessListeners.add(onConnection);
    onConnection(Date.now() < backendReadyUntil ? 'CONNECTED' : backendReadinessState);
  }
  if (Date.now() < backendReadyUntil) {
    publishReadiness('CONNECTED');
    if (onConnection) backendReadinessListeners.delete(onConnection);
    return Promise.resolve();
  }
  if (!backendReadinessPromise) {
    backendReadinessPromise = probeBackendReadiness()
      .then(() => { backendReadyUntil = Date.now() + HEALTH_CACHE_TTL_MS; })
      .finally(() => { backendReadinessPromise = null; });
  }
  const sharedProbe = backendReadinessPromise;
  return waitForReadiness(sharedProbe, signal).finally(() => {
    if (onConnection) backendReadinessListeners.delete(onConnection);
  });
}

function waitForReadiness(probe: Promise<void>, signal?: AbortSignal): Promise<void> {
  if (!signal) return probe;
  return new Promise((resolve, reject) => {
    const onAbort = () => reject(new DOMException('Processing cancelled.', 'AbortError'));
    signal.addEventListener('abort', onAbort, { once: true });
    probe.then(resolve, reject).finally(() => signal.removeEventListener('abort', onAbort));
    if (signal.aborted) onAbort();
  });
}

async function probeBackendReadiness(): Promise<void> {
  let lastError: unknown;
  for (let index = 0; index < HEALTH_RETRY_DELAYS_MS.length; index += 1) {
    const delay = HEALTH_RETRY_DELAYS_MS[index];
    if (delay > 0) {
      publishReadiness('WAITING');
      await waitForNextStatus(undefined, delay);
    }
    if (index > 0) publishReadiness('WAITING');
    else publishReadiness('CONNECTING');
    const attempt = createBoundedSignal(undefined, HEALTH_ATTEMPT_TIMEOUT_MS);
    try {
      await getHealth(attempt.signal);
      publishReadiness('CONNECTED');
      return;
    } catch (error) {
      lastError = attempt.timedOut()
        ? new ApiClientError('The backend is still starting and did not answer this readiness check.', undefined, 'BACKEND_STARTING')
        : error;
      if (!isRetryableReadinessError(lastError)) break;
    } finally {
      attempt.dispose();
    }
  }
  publishReadiness('FAILED');
  throw readinessError(lastError);
}

function isRetryableReadinessError(error: unknown): boolean {
  return !(error instanceof ApiClientError) || error.code === 'NETWORK_ERROR' ||
    error.code === 'BACKEND_STARTING' || [502, 503, 504].includes(error.status ?? 0);
}

function readinessError(error: unknown): ApiClientError {
  if (error instanceof ApiClientError && error.status !== undefined) return error;
  if (error instanceof ApiClientError && error.code === 'BACKEND_STARTING') {
    return new ApiClientError('Waiting for the processing server took too long. Please retry; your selected photo is still in this browser.', undefined, 'BACKEND_STARTING');
  }
  return new ApiClientError('Unable to connect to the processing server. Please retry; your selected photo is still in this browser.', undefined, 'NETWORK_ERROR');
}

function createBoundedSignal(parent: AbortSignal | undefined, timeoutMs: number) {
  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), timeoutMs);
  const forwardAbort = () => controller.abort();
  parent?.addEventListener('abort', forwardAbort, { once: true });
  if (parent?.aborted) forwardAbort();
  return {
    signal: controller.signal,
    timedOut: () => controller.signal.aborted && !parent?.aborted,
    dispose: () => {
      window.clearTimeout(timeout);
      parent?.removeEventListener('abort', forwardAbort);
    },
  };
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const url = apiUrl(path);
  let response: Response;
  try {
    response = await fetch(url, {
      ...init,
      headers: { Accept: 'application/json', ...init?.headers },
      cache: 'no-store',
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error;
    throw new ApiClientError(
      'The browser could not reach the configured backend. Check browser network details for CORS, TLS, DNS, or service errors.',
      undefined,
      'NETWORK_ERROR',
    );
  }

  if (!response.ok) {
    const error = (await response.json().catch(() => null)) as ApiErrorResponse | null;
    throw new ApiClientError(errorMessage(error), response.status, error?.code, error ?? undefined);
  }

  return (await response.json()) as T;
}

async function imageRequest(path: string, form: FormData, signal?: AbortSignal): Promise<Blob> {
  assertPhotoConsent();
  const url = apiUrl(path);
  let response: Response;
  try {
    response = await fetch(url, {
      method: 'POST',
      body: form,
      signal,
      headers: { Accept: 'application/json, image/jpeg, image/png' },
      cache: 'no-store',
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error;
    throw new ApiClientError(
      'The browser could not reach the configured backend. Check browser network details for CORS, TLS, DNS, or service errors.',
      undefined,
      'NETWORK_ERROR',
    );
  }

  if (!response.ok) {
    const error = (await response.json().catch(() => null)) as
      ApiErrorResponse | CropFailureResponse | null;
    throw new ApiClientError(
      error && 'detail' in error
        ? error.detail
        : (error?.message ?? 'The local backend returned an error.'),
      response.status,
      error?.code,
      error ?? undefined,
    );
  }
  return response.blob();
}

function addJsonPart(form: FormData, value: unknown): void {
  form.append('request', new Blob([JSON.stringify(value)], { type: 'application/json' }));
}

export function getHealth(signal?: AbortSignal): Promise<HealthResponse> {
  return request<HealthResponse>('/health', { signal });
}

export function getTools(signal?: AbortSignal): Promise<ToolListResponse> {
  return request<ToolListResponse>('/tools', { signal });
}

export async function getPresets(signal?: AbortSignal): Promise<PhotoPreset[]> {
  const response = await request<PresetListResponse>('/v1/passport/presets', { signal });
  return response.presets;
}

export function detectFaces(file: File, signal?: AbortSignal): Promise<FaceDetectionResponse> {
  assertPhotoConsent();
  const form = new FormData();
  form.append('file', file);
  const url = apiUrl('/v1/passport/detect');
  return fetch(url, { method: 'POST', body: form, signal,
    headers: { Accept: 'application/json' }, cache: 'no-store' }).then(async (response) => {
      if (!response.ok) {
        const error = await response.json().catch(() => null) as ApiErrorResponse | null;
        throw new ApiClientError(errorMessage(error), response.status, error?.code, error ?? undefined);
      }
      return await response.json() as FaceDetectionResponse;
    }).catch((error: unknown) => {
      if (error instanceof DOMException && error.name === 'AbortError') throw error;
      if (error instanceof ApiClientError) throw error;
      throw new ApiClientError(
        'The browser could not reach the configured backend. Check browser network details for CORS, TLS, DNS, or service errors.',
        undefined,
        'NETWORK_ERROR',
      );
    });
}

export function cropPhoto(file: File, crop: CropRequest, signal?: AbortSignal): Promise<Blob> {
  const form = new FormData();
  form.append('file', file);
  addJsonPart(form, crop);
  return imageRequest('/v1/passport/crop', form, signal);
}

export function removePhotoBackground(
  file: File,
  backgroundColor: string,
  signal?: AbortSignal,
): Promise<Blob> {
  const form = new FormData();
  form.append('file', file);
  addJsonPart(form, { backgroundColor });
  return imageRequest('/v1/passport/background', form, signal);
}

export function createLayout(
  photo: File,
  quantity: number,
  layout: LayoutRequest,
  signal?: AbortSignal,
): Promise<Blob> {
  const form = new FormData();
  for (let index = 0; index < quantity; index += 1) form.append('photos', photo);
  addJsonPart(form, layout);
  return imageRequest('/v1/passport/layout', form, signal);
}

export async function autoProcessPhoto(
  file: File,
  options: { quantity: number; backgroundColor: string; layout: LayoutRequest; presetId?: string; selectedFaceIndex?: number; mode?: 'AUTO' | 'MANUAL'; manualCrop?: { x: number; y: number; width: number; height: number } },
  signal?: AbortSignal,
  onProgress?: (status: AutoProcessJobStatus) => void,
  onConnection?: (state: BackendConnectionState) => void,
): Promise<AutoProcessResult> {
  assertPhotoConsent();
  await prepareBackend(onConnection, signal);
  const form = new FormData();
  form.append('file', file);
  addJsonPart(form, options);
  const startRequest = createBoundedSignal(signal, 30_000);
  let accepted: { jobId: string };
  try {
    accepted = await request<{ jobId: string }>('/v1/passport/auto-process/jobs', {
      method: 'POST', body: form, signal: startRequest.signal,
      headers: { Accept: 'application/json' }, cache: 'no-store',
    });
  } catch (error) {
    if (signal?.aborted) throw new DOMException('Processing cancelled.', 'AbortError');
    if (startRequest.timedOut()) {
      onConnection?.('FAILED');
      throw new ApiClientError('The backend did not accept the job within 30 seconds. Your selected photo is still available; retry when the server is ready.', undefined, 'BACKEND_TIMEOUT');
    }
    if (error instanceof ApiClientError && (error.code === 'NETWORK_ERROR' ||
      (!error.code && [502, 503, 504].includes(error.status ?? 0)))) onConnection?.('FAILED');
    throw error;
  } finally {
    startRequest.dispose();
  }
  try {
    let transientStatusFailures = 0;
    while (true) {
      if (signal?.aborted) throw new DOMException('Processing cancelled.', 'AbortError');
      let status: AutoProcessJobStatus;
      const statusRequest = createBoundedSignal(signal, 12_000);
      try {
        status = await request<AutoProcessJobStatus>(`/v1/passport/auto-process/jobs/${encodeURIComponent(accepted.jobId)}`, {
          method: 'GET', signal: statusRequest.signal, headers: { Accept: 'application/json' }, cache: 'no-store',
        });
        transientStatusFailures = 0;
      } catch (error) {
        if (signal?.aborted) throw new DOMException('Processing cancelled.', 'AbortError');
        const timedOut = statusRequest.timedOut();
        const retryable = timedOut || !(error instanceof ApiClientError) || error.code === 'NETWORK_ERROR' ||
          [502, 503, 504].includes(error.status ?? 0);
        if (!retryable || transientStatusFailures >= 2) {
          if (timedOut) throw new ApiClientError('The backend status request timed out. The job may still be running; retry or start again from this selected photo.', undefined, 'BACKEND_TIMEOUT');
          throw error;
        }
        transientStatusFailures += 1;
        await waitForNextStatus(signal, transientStatusFailures * 1_000);
        continue;
      } finally {
        statusRequest.dispose();
      }
      onProgress?.(status);
      if (status.status === 'COMPLETED') break;
      if (status.status === 'FAILED') {
        throw new ApiClientError(status.message ?? 'Photo processing failed.', status.failure ? 422 : 503,
          status.errorCode ?? status.failure?.code, status.failure ?? undefined);
      }
      if (status.status === 'CANCELLED') throw new DOMException('Processing cancelled.', 'AbortError');
      await waitForNextStatus(signal, 500);
    }
    const response = await fetch(apiUrl(`/v1/passport/auto-process/jobs/${encodeURIComponent(accepted.jobId)}/result`), {
      method: 'GET', signal, headers: { Accept: 'multipart/form-data' }, cache: 'no-store',
    }).catch((error: unknown) => {
      if (error instanceof DOMException && error.name === 'AbortError') throw error;
      throw new ApiClientError(
        'The browser could not reach the configured backend while retrieving the result. Check browser network details for CORS, TLS, DNS, or service errors.',
        undefined,
        'NETWORK_ERROR',
      );
    });
    if (!response.ok) {
      const error = await response.json().catch(() => null) as ApiErrorResponse | null;
      throw new ApiClientError(error?.detail ?? error?.title ?? 'The local backend returned an error.', response.status, error?.code, error ?? undefined);
    }
    const parts = await response.formData();
    const manifestPart = parts.get('manifest');
    const crop = parts.get('crop');
    const foreground = parts.get('foreground');
    const photo = parts.get('photo');
    const sheet = parts.get('sheet');
    const pdf = parts.get('pdf');
    if (typeof manifestPart !== 'string' || !(crop instanceof Blob) || !(foreground instanceof Blob) || !(photo instanceof Blob) || !(sheet instanceof Blob) || !(pdf instanceof Blob))
      throw new ApiClientError('The backend returned an incomplete processing result.');
    return { manifest: JSON.parse(manifestPart) as AutoProcessResult['manifest'], crop, foreground, photo, sheet, pdf };
  } catch (error) {
    if (signal?.aborted) {
      void fetch(apiUrl(`/v1/passport/auto-process/jobs/${encodeURIComponent(accepted.jobId)}`), {
        method: 'DELETE', cache: 'no-store',
      }).catch(() => undefined);
    }
    throw error;
  }
}

function waitForNextStatus(signal?: AbortSignal, delayMs = 500): Promise<void> {
  return new Promise((resolve, reject) => {
    const finish = () => {
      signal?.removeEventListener('abort', onAbort);
      resolve();
    };
    const onAbort = () => {
      window.clearTimeout(timer);
      signal?.removeEventListener('abort', onAbort);
      reject(new DOMException('Processing cancelled.', 'AbortError'));
    };
    const timer = window.setTimeout(finish, delayMs);
    signal?.addEventListener('abort', onAbort, { once: true });
    if (signal?.aborted) onAbort();
  });
}
