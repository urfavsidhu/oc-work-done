import type { ApiErrorResponse, HealthResponse, ToolListResponse } from './types';

const configuredBaseUrl = import.meta.env.VITE_API_BASE_URL ?? 'http://127.0.0.1:8080/api';
const apiBaseUrl = configuredBaseUrl.replace(/\/+$/, '');

export class ApiClientError extends Error {
  constructor(
    message: string,
    readonly status?: number,
    readonly code?: string,
  ) {
    super(message);
    this.name = 'ApiClientError';
  }
}

async function request<T>(path: string): Promise<T> {
  let response: Response;
  try {
    response = await fetch(`${apiBaseUrl}${path}`, {
      headers: { Accept: 'application/json' },
      cache: 'no-store',
    });
  } catch {
    throw new ApiClientError('The local backend could not be reached.');
  }

  if (!response.ok) {
    const error = (await response.json().catch(() => null)) as ApiErrorResponse | null;
    throw new ApiClientError(
      error?.detail ?? 'The local backend returned an error.',
      response.status,
      error?.code,
    );
  }

  return (await response.json()) as T;
}

export function getHealth(): Promise<HealthResponse> {
  return request<HealthResponse>('/health');
}

export function getTools(): Promise<ToolListResponse> {
  return request<ToolListResponse>('/tools');
}
