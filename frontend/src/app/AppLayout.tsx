import { NavLink, Outlet } from 'react-router-dom';
import { BackendConnectionStatus } from '../features/shared/BackendConnectionStatus';

const navClass = ({ isActive }: { isActive: boolean }) =>
  `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-semibold transition-colors ${isActive ? 'bg-blue-500/15 text-blue-200' : 'text-slate-300 hover:bg-slate-800 hover:text-white'}`;

export function AppLayout() {
  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 lg:grid lg:grid-cols-[250px_minmax(0,1fr)]">
      <a
        className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-lg focus:bg-white focus:px-4 focus:py-2 focus:text-slate-950"
        href="#main-content"
      >
        Skip to content
      </a>
      <aside className="border-b border-slate-800 bg-slate-900 lg:sticky lg:top-0 lg:h-screen lg:border-b-0 lg:border-r">
        <div className="flex items-center justify-between gap-3 px-5 py-4 lg:block lg:px-5 lg:py-7">
          <NavLink aria-label="OC Work Done dashboard" className="flex items-center gap-3" to="/">
            <span
              aria-hidden="true"
              className="grid size-11 place-items-center rounded-xl border border-blue-400/40 bg-blue-500/15 text-lg font-black tracking-tighter text-blue-200 shadow-inner shadow-blue-400/10"
            >
              OC
            </span>
            <span className="min-w-0">
              <span className="block text-sm font-bold tracking-tight text-white">
                OC Work Done
              </span>
              <span className="mt-0.5 block text-[11px] text-slate-400">
                Everyday tasks. One click away.
              </span>
            </span>
          </NavLink>
          <div className="hidden lg:mt-8 lg:block">
            <BackendConnectionStatus />
          </div>
        </div>
        <nav
          aria-label="Main navigation"
          className="flex gap-2 overflow-x-auto px-4 pb-4 lg:flex-col lg:px-3"
        >
          <NavLink className={navClass} end to="/">
            <span aria-hidden="true">⌂</span> Dashboard
          </NavLink>
          <NavLink className={navClass} to="/passport-photo">
            <span aria-hidden="true">▣</span> Passport Photo
          </NavLink>
        </nav>
        <div className="hidden px-5 pb-5 lg:absolute lg:bottom-0 lg:block">
          <p className="max-w-[200px] text-xs leading-5 text-slate-500">
            Private, local processing on this device.
          </p>
        </div>
      </aside>
      <div className="flex min-h-screen min-w-0 flex-col">
        <header className="flex items-center justify-between border-b border-slate-800 bg-slate-950/90 px-5 py-3 lg:hidden">
          <p className="text-xs font-semibold uppercase tracking-wider text-slate-400">Workspace</p>
          <BackendConnectionStatus />
        </header>
        <main
          id="main-content"
          className="mx-auto w-full max-w-[1440px] flex-1 px-4 py-6 sm:px-6 lg:px-10 lg:py-9"
        >
          <Outlet />
        </main>
        <footer className="border-t border-slate-800 px-5 py-4 text-center text-xs text-slate-500 lg:text-left lg:px-10">
          OC Work Done <span className="mx-1 text-slate-700">·</span> Local by design
        </footer>
      </div>
    </div>
  );
}
