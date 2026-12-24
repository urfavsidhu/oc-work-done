import assert from 'node:assert/strict';
import test from 'node:test';
import type { ToolDescriptor } from '../../api/types';
import { featuredToolIds, filterTools, mergeBackendTools, toolCatalog } from './toolCatalog.ts';

test('catalog includes the requested services as planned tools', () => {
  assert.equal(toolCatalog.length, 37);
  assert.equal(new Set(toolCatalog.map((tool) => tool.id)).size, 37);
  assert.ok(
    toolCatalog
      .filter((tool) => tool.id !== 'passport-photo-maker')
      .every((tool) => tool.status === 'coming-soon' && !tool.route),
  );
});

test('featured catalog entries match the requested four featured services', () => {
  assert.deepEqual(
    featuredToolIds.map((id) => toolCatalog.find((tool) => tool.id === id)?.name),
    ['Passport Photo Maker', 'Form Upload Ready', 'Smart Document Scanner', 'Signature Extractor'],
  );
});

test('search matches service name, description, category, and keywords', () => {
  assert.deepEqual(
    filterTools(toolCatalog, 'passport', 'All Tools').map((tool) => tool.id),
    ['passport-photo-maker'],
  );
  assert.ok(
    filterTools(toolCatalog, 'portrait', 'All Tools').some(
      (tool) => tool.id === 'background-remover',
    ),
  );
  assert.ok(
    filterTools(toolCatalog, 'students', 'All Tools').every((tool) => tool.category === 'Students'),
  );
});

test('category and search filters apply together and empty searches are supported', () => {
  const result = filterTools(toolCatalog, 'scan', 'Documents');
  assert.deepEqual(
    result.map((tool) => tool.id),
    ['smart-document-scanner', 'image-to-editable-text'],
  );
  assert.deepEqual(filterTools(toolCatalog, 'no matching tool', 'All Tools'), []);
  assert.equal(filterTools(toolCatalog, '   ', 'Images').length, 7);
});

test('backend metadata remains authoritative for the registered Passport tool', () => {
  const backend: ToolDescriptor[] = [
    {
      id: 'passport-photo-maker',
      displayName: 'Passport Photo Maker',
      description: 'Prepare passport photo crops and A4 sheets locally.',
      category: 'Photo',
      route: '/passport-photo',
      availability: 'COMING_SOON',
    },
  ];
  const merged = mergeBackendTools(toolCatalog, backend);
  const passport = merged.find((tool) => tool.id === 'passport-photo-maker');
  assert.equal(passport?.status, 'coming-soon');
  assert.equal(passport?.route, '/passport-photo');
  assert.equal(passport?.category, 'Images');
  assert.equal(merged.find((tool) => tool.id === 'background-remover')?.status, 'coming-soon');
});

test('available and unavailable backend states map to working and disabled UI states', () => {
  const available = mergeBackendTools(toolCatalog, [
    {
      id: 'passport-photo-maker',
      displayName: 'Passport Photo Maker',
      description: 'Prepare passport photo crops and A4 sheets locally.',
      category: 'Photo',
      route: '/passport-photo',
      availability: 'AVAILABLE',
    },
  ]);
  const unavailable = mergeBackendTools(toolCatalog, [
    {
      id: 'passport-photo-maker',
      displayName: 'Passport Photo Maker',
      description: 'Prepare passport photo crops and A4 sheets locally.',
      category: 'Photo',
      route: '/passport-photo',
      availability: 'UNAVAILABLE',
    },
  ]);
  assert.equal(available[0]?.status, 'available');
  assert.equal(unavailable[0]?.status, 'disabled');
});
