import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import {
  hasCurrentRemotePhotoConsent,
  REMOTE_PHOTO_CONSENT_POLICY_VERSION,
  REMOTE_PHOTO_CONSENT_STORAGE_KEY,
  removeRemotePhotoConsent,
  saveRemotePhotoConsent,
  type ConsentStorage,
} from './remotePhotoConsent.ts';

function memoryStorage(initial: Record<string, string> = {}) {
  const values = new Map(Object.entries(initial));
  const storage: ConsentStorage = {
    getItem: (key) => values.get(key) ?? null,
    setItem: (key, value) => { values.set(key, value); },
    removeItem: (key) => { values.delete(key); },
  };
  return { storage, values };
}

describe('versioned remote photo processing consent', () => {
  it('requires the current policy version and rejects an older consent', () => {
    const old = memoryStorage({ [REMOTE_PHOTO_CONSENT_STORAGE_KEY]: '0' });
    const current = memoryStorage({ [REMOTE_PHOTO_CONSENT_STORAGE_KEY]: REMOTE_PHOTO_CONSENT_POLICY_VERSION });
    assert.equal(hasCurrentRemotePhotoConsent(old.storage), false);
    assert.equal(hasCurrentRemotePhotoConsent(current.storage), true);
  });

  it('stores only the consent version and can revoke it', () => {
    const { storage, values } = memoryStorage();
    assert.equal(saveRemotePhotoConsent(storage), true);
    assert.deepEqual([...values.entries()], [[REMOTE_PHOTO_CONSENT_STORAGE_KEY, REMOTE_PHOTO_CONSENT_POLICY_VERSION]]);
    assert.equal(hasCurrentRemotePhotoConsent(storage), true);
    assert.equal(removeRemotePhotoConsent(storage), true);
    assert.equal(hasCurrentRemotePhotoConsent(storage), false);
  });

  it('does not silently report consent when browser storage is unavailable', () => {
    assert.equal(saveRemotePhotoConsent(null), false);
    assert.equal(hasCurrentRemotePhotoConsent(null), false);
  });
});
