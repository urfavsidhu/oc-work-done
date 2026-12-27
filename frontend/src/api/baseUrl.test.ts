import assert from 'node:assert/strict';
import test from 'node:test';
import { isLoopbackApiBaseUrl, resolveApiBaseUrl } from './baseUrl.ts';

test('uses loopback default only for development', () => {
  assert.equal(resolveApiBaseUrl(undefined, false), 'http://127.0.0.1:18080/api');
  assert.throws(() => resolveApiBaseUrl(undefined, true), /not configured/);
});

test('accepts explicit localhost and HTTPS production API URLs', () => {
  assert.equal(resolveApiBaseUrl('http://127.0.0.1:8080/api/', true), 'http://127.0.0.1:8080/api');
  const remote = resolveApiBaseUrl('https://ocwd-api.onrender.com/api', true);
  assert.equal(remote, 'https://ocwd-api.onrender.com/api');
  assert.equal(isLoopbackApiBaseUrl(remote), false);
});

test('adds one api segment and rejects duplicate or unsafe destinations', () => {
  assert.equal(resolveApiBaseUrl('https://ocwd-api.onrender.com', true), 'https://ocwd-api.onrender.com/api');
  assert.throws(() => resolveApiBaseUrl('https://host.example/api/api', true), /duplicate/);
  assert.throws(() => resolveApiBaseUrl('https://name:secret@host.example/api', true), /credentials/);
  assert.throws(() => resolveApiBaseUrl('http://host.example/api', true), /HTTPS/);
  assert.throws(() => resolveApiBaseUrl('ftp://host.example/api', false), /HTTP or HTTPS/);
});
