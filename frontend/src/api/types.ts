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
}
