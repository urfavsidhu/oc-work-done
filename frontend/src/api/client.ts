import type {
  ApiErrorResponse,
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

const configuredBaseUrl = import.meta.env.VITE_API_BASE_URL ?? 'http://127.0.0.1:18080/api';
const apiBaseUrl = configuredBaseUrl.replace(/\/+$/, '');

function localApiUrl(path: string): string {
  let url: URL;
  try {
    url = new URL(`${apiBaseUrl}${path}`);
  } catch {
    throw new ApiClientError('The local API address is invalid.');
  }
  if (
    !['http:', 'https:'].includes(url.protocol) ||
    !['localhost', '127.0.0.1', '[::1]', '::1'].includes(url.hostname.toLowerCase()) ||
    url.username !== '' ||
    url.password !== ''
  ) {
    throw new ApiClientError('Photo processing is restricted to a loopback API address.');
  }
  return url.toString();
}

function errorMessage(error: ApiErrorResponse | null): string {
  return error?.detail ?? 'The local backend returned an error.';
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
  const url = localApiUrl(path);
  let response: Response;
  try {
    response = await fetch(url, {
      ...init,
      headers: { Accept: 'application/json', ...init?.headers },
      cache: 'no-store',
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error;
    throw new ApiClientError('The local backend could not be reached.');
  }

  if (!response.ok) {
    const error = (await response.json().catch(() => null)) as ApiErrorResponse | null;
    throw new ApiClientError(errorMessage(error), response.status, error?.code, error ?? undefined);
  }

  return (await response.json()) as T;
}

async function imageRequest(path: string, form: FormData, signal?: AbortSignal): Promise<Blob> {
  const url = localApiUrl(path);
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
    throw new ApiClientError('The local backend could not be reached.');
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
  const form = new FormData();
  form.append('file', file);
  return request<FaceDetectionResponse>('/v1/passport/detect', {
    method: 'POST',
    body: form,
    signal,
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
  options: { quantity: number; backgroundColor: string; layout: LayoutRequest },
  signal?: AbortSignal,
): Promise<AutoProcessResult> {
  const form = new FormData();
  form.append('file', file);
  addJsonPart(form, options);
  const response = await fetch(localApiUrl('/v1/passport/auto-process'), {
    method: 'POST', body: form, signal,
    headers: { Accept: 'multipart/form-data, application/json' }, cache: 'no-store',
  }).catch((error: unknown) => {
    if (error instanceof DOMException && error.name === 'AbortError') throw error;
    throw new ApiClientError('The local backend could not be reached.');
  });
  if (!response.ok) {
    const error = await response.json().catch(() => null) as ApiErrorResponse | CropFailureResponse | null;
    throw new ApiClientError(error && 'detail' in error ? error.detail : error?.message ?? 'The local backend returned an error.', response.status, error?.code, error ?? undefined);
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
}
