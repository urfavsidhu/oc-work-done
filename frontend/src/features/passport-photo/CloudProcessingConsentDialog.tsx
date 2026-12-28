import { useEffect, useRef, useState } from 'react';

interface CloudProcessingConsentDialogProps {
  open: boolean;
  hasConsent: boolean;
  onClose: () => void;
  onAccept: () => void;
  onRevoke: () => void;
}

export function CloudProcessingConsentDialog({
  open,
  hasConsent,
  onClose,
  onAccept,
  onRevoke,
}: CloudProcessingConsentDialogProps) {
  const [acknowledged, setAcknowledged] = useState(false);
  const dialogRef = useRef<HTMLElement>(null);
  useEffect(() => {
    if (open) {
      setAcknowledged(false);
      const previousFocus = document.activeElement instanceof HTMLElement ? document.activeElement : null;
      dialogRef.current?.focus();
      return () => previousFocus?.focus();
    }
  }, [open]);
  if (!open) return null;

  return (
    <div className="consent-backdrop" onMouseDown={(event) => {
      if (event.target === event.currentTarget) onClose();
    }}>
      <section
        aria-labelledby="cloud-consent-title"
        aria-modal="true"
        className="consent-dialog"
        ref={dialogRef}
        onKeyDown={(event) => {
          if (event.key === 'Escape') onClose();
          if (event.key === 'Tab') {
            const focusable = event.currentTarget.querySelectorAll<HTMLElement>(
              'input:not(:disabled), button:not(:disabled)',
            );
            const first = focusable.item(0);
            const last = focusable.item(focusable.length - 1);
            if (event.shiftKey && (document.activeElement === first || document.activeElement === event.currentTarget)) {
              event.preventDefault();
              last?.focus();
            } else if (!event.shiftKey && document.activeElement === last) {
              event.preventDefault();
              first?.focus();
            }
          }
        }}
        role="dialog"
        tabIndex={-1}
      >
        <p className="eyebrow">Privacy choice</p>
        <h2 className="mt-2 text-xl font-semibold text-neutral-900" id="cloud-consent-title">
          Remote photo processing
        </h2>
        <div className="mt-3 space-y-3 text-sm leading-6 text-neutral-700">
          <p>
            OC Work Done is configured to send selected photographs over HTTPS to its Render backend for face detection, cropping, background removal, and A4 generation. Processing happens on that remote service, not only in this browser.
          </p>
          <p>
            The application does not intentionally save photographs. The backend processes them in memory and may use temporary request files; Render may handle service and network metadata. This choice is specifically for remote photograph processing and is separate from accepting a general privacy policy.
          </p>
          <p>Only the consent policy version is stored in this browser when storage is available; uploaded photographs are never stored in localStorage. You can review or revoke consent at any time near the upload control. A policy version change requires renewed consent.</p>
        </div>
        {hasConsent ? (
          <div className="mt-5 flex flex-wrap justify-end gap-2">
            <button className="btn-quiet" onClick={onClose} type="button">Keep consent</button>
            <button className="btn-secondary" onClick={onRevoke} type="button">Revoke remote photo consent</button>
          </div>
        ) : (
          <>
            <label className="mt-5 flex items-start gap-3 text-sm leading-5 text-neutral-800">
              <input
                checked={acknowledged}
                className="mt-1 size-4 accent-neutral-900"
                onChange={(event) => setAcknowledged(event.currentTarget.checked)}
                type="checkbox"
              />
              <span>I agree to send photographs I choose to the configured remote backend for the processing described above.</span>
            </label>
            <div className="mt-5 flex flex-wrap justify-end gap-2">
              <button className="btn-quiet" onClick={onClose} type="button">Not now</button>
              <button className="btn-primary" disabled={!acknowledged} onClick={onAccept} type="button">
                Allow remote photo processing
              </button>
            </div>
          </>
        )}
      </section>
    </div>
  );
}
