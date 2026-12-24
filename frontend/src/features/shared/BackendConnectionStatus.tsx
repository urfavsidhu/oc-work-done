import { useEffect, useState } from 'react';
import { getHealth } from '../../api/client';

type ConnectionState = 'checking' | 'connected' | 'disconnected';

export function BackendConnectionStatus() {
  const [state, setState] = useState<ConnectionState>('checking');

  useEffect(() => {
    let active = true;
    getHealth()
      .then(() => active && setState('connected'))
      .catch(() => active && setState('disconnected'));
    return () => {
      active = false;
    };
  }, []);

  const label = {
    checking: 'Checking backendâ€¦',
    connected: 'Backend connected',
    disconnected: 'Backend offline',
  }[state];

  const color =
    state === 'connected'
      ? 'text-green-800'
      : state === 'disconnected'
        ? 'text-amber-800'
        : 'text-neutral-600';
  return (
    <p aria-live="polite" className={`flex items-center gap-2 text-xs ${color}`}>
      <span aria-hidden="true" className="status-dot" />
      {label}
    </p>
  );
}
