// Increment when the destination, purpose, retention, or material processing terms change.
export const REMOTE_PHOTO_CONSENT_POLICY_VERSION = '1';
export const REMOTE_PHOTO_CONSENT_STORAGE_KEY = 'oc-work-done.remote-photo-processing-consent';

export interface ConsentStorage {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

function browserStorage(): ConsentStorage | null {
  try {
    return typeof window === 'undefined' ? null : window.localStorage;
  } catch {
    return null;
  }
}

export function hasCurrentRemotePhotoConsent(storage: ConsentStorage | null = browserStorage()): boolean {
  try {
    return storage?.getItem(REMOTE_PHOTO_CONSENT_STORAGE_KEY) === REMOTE_PHOTO_CONSENT_POLICY_VERSION;
  } catch {
    return false;
  }
}

export function saveRemotePhotoConsent(storage: ConsentStorage | null = browserStorage()): boolean {
  try {
    if (!storage) return false;
    storage.setItem(REMOTE_PHOTO_CONSENT_STORAGE_KEY, REMOTE_PHOTO_CONSENT_POLICY_VERSION);
    return true;
  } catch {
    return false;
  }
}

export function removeRemotePhotoConsent(storage: ConsentStorage | null = browserStorage()): boolean {
  try {
    if (!storage) return false;
    storage.removeItem(REMOTE_PHOTO_CONSENT_STORAGE_KEY);
    return storage.getItem(REMOTE_PHOTO_CONSENT_STORAGE_KEY) === null;
  } catch {
    return false;
  }
}
