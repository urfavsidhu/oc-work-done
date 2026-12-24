import type { ComponentType } from 'react';
import { PassportPhotoPage } from '../passport-photo/PassportPhotoPage';

export interface ToolUiDefinition {
  component: ComponentType;
}

export type ToolId = 'passport-photo-maker';

export const toolUiRegistry = {
  'passport-photo-maker': {
    component: PassportPhotoPage,
  },
} satisfies Record<ToolId, ToolUiDefinition>;
