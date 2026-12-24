import { useState } from 'react';
import { Link, Outlet } from 'react-router-dom';
import { BackendConnectionStatus } from '../features/shared/BackendConnectionStatus';

export function AppLayout() {
  const [menuOpen, setMenuOpen] = useState(false);

  function closeMenu() {
    setMenuOpen(false);
  }

  return (
    <div className="site-shell">
      <a className="skip-link" href="#main-content">
        Skip to content
      </a>
      <header className="site-header">
        <div className="site-header-inner">
          <Link aria-label="OC Work Done home" className="brand-link" onClick={closeMenu} to="/">
            <span aria-hidden="true" className="brand-mark">
              OC
            </span>
            <span className="brand-name">OC Work Done</span>
          </Link>
          <button
            aria-controls="primary-navigation"
            aria-expanded={menuOpen}
            aria-label={menuOpen ? 'Close navigation menu' : 'Open navigation menu'}
            className="mobile-menu-toggle"
            onClick={() => setMenuOpen((open) => !open)}
            type="button"
          >
            <span />
            <span />
          </button>
          <nav
            aria-label="Main navigation"
            className={`site-nav ${menuOpen ? 'site-nav-open' : ''}`}
            id="primary-navigation"
          >
            <Link onClick={closeMenu} to="/">
              Home
            </Link>
            <a href="/#tools" onClick={closeMenu}>
              All Tools
            </a>
            <a href="/#how-it-works" onClick={closeMenu}>
              How It Works
            </a>
            <a className="nav-cta" href="/#tools" onClick={closeMenu}>
              Explore Tools <span aria-hidden="true">↗</span>
            </a>
          </nav>
        </div>
      </header>
      <div className="connection-strip">
        <div className="connection-strip-inner">
          <span>Everyday tasks. One click away.</span>
          <BackendConnectionStatus />
        </div>
      </div>
      <main id="main-content" className="site-main">
        <Outlet />
      </main>
      <footer className="site-footer">
        <div className="site-footer-inner">
          <Link aria-label="OC Work Done home" className="brand-link footer-brand" to="/">
            <span aria-hidden="true" className="brand-mark">
              OC
            </span>
            <span className="brand-name">OC Work Done</span>
          </Link>
          <p>Everyday tasks. One click away.</p>
          <nav aria-label="Footer navigation" className="footer-nav">
            <Link to="/">Home</Link>
            <a href="/#tools">All Tools</a>
            <a href="/#how-it-works">How It Works</a>
          </nav>
          <small>© {new Date().getFullYear()} OC Work Done</small>
        </div>
      </footer>
    </div>
  );
}
