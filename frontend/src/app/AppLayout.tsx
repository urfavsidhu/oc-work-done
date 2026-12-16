import { NavLink, Outlet } from 'react-router-dom';
import { BackendConnectionStatus } from '../features/shared/BackendConnectionStatus';

export function AppLayout() {
  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-6 py-4">
          <NavLink to="/" className="text-xl font-bold tracking-tight text-indigo-950">
            OC Work Done
          </NavLink>
          <nav aria-label="Main navigation" className="flex items-center gap-5 text-sm font-medium">
            <NavLink
              to="/"
              className={({ isActive }) => (isActive ? 'text-indigo-700' : 'text-slate-600')}
            >
              Dashboard
            </NavLink>
            <NavLink
              to="/passport-photo"
              className={({ isActive }) => (isActive ? 'text-indigo-700' : 'text-slate-600')}
            >
              Passport Photo
            </NavLink>
          </nav>
          <BackendConnectionStatus />
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-6 py-10">
        <Outlet />
      </main>
      <footer className="mx-auto max-w-6xl px-6 pb-8 text-xs text-slate-500">
        Everyday tasks. One click away.
      </footer>
    </div>
  );
}
