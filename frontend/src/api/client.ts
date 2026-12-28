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

let cloudPhotoConsent = false;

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

export function grantCloudPhotoConsent(): void {
  cloudPhotoConsent = true;
}

export function hasCloudPhotoConsent(): boolean {
  return cloudPhotoConsent;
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
    throw new ApiClientError('The configured backend could not be reached. Check the API address and service status.');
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
    throw new ApiClientError('The configured backend could not be reached. Check the API address and service status.');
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
      throw new ApiClientError('The configured backend could not be reached. Check the API address and service status.');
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
): Promise<AutoProcessResult> {
  assertPhotoConsent();
  const form = new FormData();
  form.append('file', file);
  addJsonPart(form, options);
  const accepted = await request<{ jobId: string }>('/v1/passport/auto-process/jobs', {
    method: 'POST', body: form, signal,
    headers: { Accept: 'application/json' }, cache: 'no-store',
  });
  try {
    while (true) {
      if (signal?.aborted) throw new DOMException('Processing cancelled.', 'AbortError');
      const status = await request<AutoProcessJobStatus>(`/v1/passport/auto-process/jobs/${encodeURIComponent(accepted.jobId)}`, {
        method: 'GET', signal, headers: { Accept: 'application/json' }, cache: 'no-store',
      });
      onProgress?.(status);
      if (status.status === 'COMPLETED') break;
      if (status.status === 'FAILED') {
        throw new ApiClientError(status.message ?? 'Photo processing failed.', status.failure ? 422 : 503,
          status.errorCode ?? status.failure?.code, status.failure ?? undefined);
      }
      if (status.status === 'CANCELLED') throw new DOMException('Processing cancelled.', 'AbortError');
      await waitForNextStatus(signal);
    }
    const response = await fetch(apiUrl(`/v1/passport/auto-process/jobs/${encodeURIComponent(accepted.jobId)}/result`), {
      method: 'GET', signal, headers: { Accept: 'multipart/form-data' }, cache: 'no-store',
    }).catch((error: unknown) => {
      if (error instanceof DOMException && error.name === 'AbortError') throw error;
      throw new ApiClientError('The local backend could not be reached while retrieving the result.');
    });
    if (!response.ok) {
      const error = await response.json().catch(() => null) as ApiErrorResponse | null;
      throw new ApiClientError(error?.detail ?? error?.title ?? 'The local backend returned an error.', response.status, error?.code, error ?? undefined);
    }
    const parts = await response.formData();
    const manifestPart = parts.get('manifest');
    const crop = parts.get('crop');
    const photo = parts.get('photo');
    const sheet = parts.get('sheet');
    const pdf = parts.get('pdf');
    if (typeof manifestPart !== 'string' || !(crop instanceof Blob) || !(photo instanceof Blob) || !(sheet instanceof Blob) || !(pdf instanceof Blob))
      throw new ApiClientError('The backend returned an incomplete processing result.');
    return { manifest: JSON.parse(manifestPart) as AutoProcessResult['manifest'], crop, photo, sheet, pdf };
  } catch (error) {
    if (signal?.aborted) {
      void fetch(apiUrl(`/v1/passport/auto-process/jobs/${encodeURIComponent(accepted.jobId)}`), {
        method: 'DELETE', cache: 'no-store',
      }).catch(() => undefined);
    }
    throw error;
  }
}

function waitForNextStatus(signal?: AbortSignal): Promise<void> {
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
    const timer = window.setTimeout(finish, 350);
    signal?.addEventListener('abort', onAbort, { once: true });
    if (signal?.aborted) onAbort();
  });
}
