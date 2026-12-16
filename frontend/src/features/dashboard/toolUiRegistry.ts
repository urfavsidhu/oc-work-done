import type { ComponentType } from 'react';
import { PassportPhotoPage } from '../passport-photo/PassportPhotoPage';

export interface ToolUiDefinition {
  route: string;
  component: ComponentType;
}

export type ToolId = 'passport-photo-maker';

export const toolUiRegistry = {
  'passport-photo-maker': {
    route: '/passport-photo',
    component: PassportPhotoPage,
  },
} satisfies Record<ToolId, ToolUiDefinition>;
