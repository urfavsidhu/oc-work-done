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
    checking: 'Checking backend…',
    connected: 'Backend connected',
    disconnected: 'Backend offline',
  }[state];

  return (
    <p
      aria-live="polite"
      className={`text-xs ${state === 'connected' ? 'text-emerald-700' : 'text-slate-500'}`}
    >
      {label}
    </p>
  );
}
