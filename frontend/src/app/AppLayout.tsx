import { NavLink, Outlet } from 'react-router-dom';
import { BackendConnectionStatus } from '../features/shared/BackendConnectionStatus';

const navClass = ({ isActive }: { isActive: boolean }) =>
  `nav-link ${isActive ? 'nav-link-active' : ''}`;

export function AppLayout() {
  return (
    <div className="app-shell">
      <a className="skip-link" href="#main-content">
        Skip to content
      </a>
      <aside className="app-sidebar">
        <div className="brand-lockup">
          <NavLink aria-label="OC Work Done dashboard" className="brand-link" to="/">
            <span aria-hidden="true" className="brand-mark">
              OC
            </span>
            <span className="brand-copy">
              <span className="brand-name">OC Work Done</span>
              <span className="brand-tagline">Everyday tasks. One click away.</span>
            </span>
          </NavLink>
          <div className="sidebar-connection">
            <BackendConnectionStatus />
          </div>
        </div>

        <div className="nav-caption">WORKSPACE</div>
        <nav aria-label="Main navigation" className="primary-nav">
          <NavLink className={navClass} end to="/">
            <svg aria-hidden="true" className="nav-icon" fill="none" viewBox="0 0 24 24">
              <path
                d="m3.5 10 8.5-7 8.5 7v9.25a1.25 1.25 0 0 1-1.25 1.25h-5.5v-6h-3.5v6h-5.5A1.25 1.25 0 0 1 3.5 19.25V10Z"
                stroke="currentColor"
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth="1.7"
              />
            </svg>
            <span>Dashboard</span>
          </NavLink>
          <NavLink className={navClass} to="/passport-photo">
            <svg aria-hidden="true" className="nav-icon" fill="none" viewBox="0 0 24 24">
              <rect
                height="16"
                rx="2.2"
                stroke="currentColor"
                strokeWidth="1.7"
                width="16"
                x="4"
                y="4"
              />
              <circle cx="12" cy="10" r="2.5" stroke="currentColor" strokeWidth="1.6" />
              <path
                d="M7.5 18c.7-2.4 2.2-3.6 4.5-3.6s3.8 1.2 4.5 3.6"
                stroke="currentColor"
                strokeLinecap="round"
                strokeWidth="1.6"
              />
            </svg>
            <span>Passport Photo</span>
          </NavLink>
        </nav>

        <div className="sidebar-footnote">
          <span aria-hidden="true" className="privacy-icon">
            <svg fill="none" viewBox="0 0 24 24">
              <path
                d="M7 10V7a5 5 0 0 1 10 0v3m-11 0h12a1 1 0 0 1 1 1v9H5v-9a1 1 0 0 1 1-1Zm6 4v2"
                stroke="currentColor"
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth="1.6"
              />
            </svg>
          </span>
          <p>Private, local processing on this device.</p>
        </div>
      </aside>

      <div className="app-content">
        <header className="mobile-topbar">
          <span className="topbar-label">LOCAL WORKSPACE</span>
          <BackendConnectionStatus />
        </header>
        <main id="main-content" className="app-main">
          <Outlet />
        </main>
        <footer className="app-footer">
          <span>OC Work Done</span>
          <span aria-hidden="true" className="footer-divider" />
          <span>Local by design</span>
        </footer>
      </div>
    </div>
  );
}
