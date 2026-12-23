import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { getTools } from '../../api/client';
import type { ToolDescriptor } from '../../api/types';
import { toolUiRegistry, type ToolId } from './toolUiRegistry';

function isKnownToolId(toolId: string): toolId is ToolId {
  return Object.hasOwn(toolUiRegistry, toolId);
}

export function DashboardPage() {
  const [tools, setTools] = useState<ToolDescriptor[] | null>(null);
  const [loadFailed, setLoadFailed] = useState(false);
  const [reload, setReload] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setLoadFailed(false);
    getTools(controller.signal)
      .then((response) => setTools(response.tools))
      .catch((error: unknown) => {
        if (!(error instanceof DOMException && error.name === 'AbortError')) setLoadFailed(true);
      });
    return () => controller.abort();
  }, [reload]);

  return (
    <section className="dashboard-page">
      <header className="dashboard-hero">
        <div className="dashboard-hero-copy">
          <p className="eyebrow">Your local workspace</p>
          <h1 className="dashboard-title">Everyday tasks, made simpler.</h1>
          <p className="dashboard-intro">
            A focused set of practical tools that run on your device. Start with the passport photo
            workspace.
          </p>
        </div>
        <div aria-hidden="true" className="dashboard-hero-mark">
          <span>OC</span>
          <span className="hero-mark-orbit" />
        </div>
      </header>

      {loadFailed && (
        <div role="alert" className="dashboard-error">
          <div>
            <p className="font-semibold text-amber-100">Tool information could not be loaded.</p>
            <p className="mt-1 text-sm text-slate-300">
              Check the local backend connection and retry.
            </p>
          </div>
          <button
            className="btn-secondary"
            onClick={() => setReload((value) => value + 1)}
            type="button"
          >
            Retry
          </button>
        </div>
      )}
      {tools === null && !loadFailed && (
        <p aria-live="polite" className="dashboard-loading">
          <span aria-hidden="true" className="loading-mark" />
          Loading your tools…
        </p>
      )}
      {tools !== null && (
        <div className="tool-grid">
          {tools.map((tool) => {
            const ui = isKnownToolId(tool.id) ? toolUiRegistry[tool.id] : undefined;
            const route = ui?.route ?? tool.route;
            const available = tool.availability === 'AVAILABLE';
            const canOpen = Boolean(ui && tool.availability !== 'UNAVAILABLE');
            return (
              <article key={tool.id} className="tool-card">
                <div className="tool-card-topline">
                  <span aria-hidden="true" className="tool-card-icon">
                    <svg fill="none" viewBox="0 0 24 24">
                      <rect
                        height="16"
                        rx="2.2"
                        stroke="currentColor"
                        strokeWidth="1.6"
                        width="16"
                        x="4"
                        y="4"
                      />
                      <circle cx="12" cy="10" r="2.3" stroke="currentColor" strokeWidth="1.5" />
                      <path
                        d="M7.5 18c.7-2.4 2.2-3.6 4.5-3.6s3.8 1.2 4.5 3.6"
                        stroke="currentColor"
                        strokeLinecap="round"
                        strokeWidth="1.5"
                      />
                    </svg>
                  </span>
                  <span
                    className={`availability-pill ${available ? 'availability-available' : tool.availability === 'UNAVAILABLE' ? 'availability-unavailable' : 'availability-planned'}`}
                  >
                    {tool.availability === 'COMING_SOON'
                      ? 'Coming soon'
                      : tool.availability === 'AVAILABLE'
                        ? 'Available'
                        : 'Unavailable'}
                  </span>
                </div>
                <p className="tool-category">{tool.category}</p>
                <h2 className="tool-card-title">{tool.displayName}</h2>
                <p className="tool-card-description">{tool.description}</p>
                <div className="tool-card-action">
                  {canOpen ? (
                    <Link className="btn-primary" to={route}>
                      Open workspace
                      <span aria-hidden="true" className="button-arrow">
                        →
                      </span>
                    </Link>
                  ) : (
                    <p className="text-sm text-slate-400">
                      {ui
                        ? 'This tool is unavailable.'
                        : 'No workspace is registered for this tool.'}
                    </p>
                  )}
                  {tool.availability === 'COMING_SOON' && ui && (
                    <p className="mt-3 text-xs leading-5 text-slate-400">
                      Manual crop and A4 layout are ready. Automatic face detection is not available
                      yet.
                    </p>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}

      <section className="privacy-card">
        <span aria-hidden="true" className="privacy-card-icon">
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
        <div>
          <h2 className="privacy-card-title">Private by default</h2>
          <p className="privacy-card-copy">
            Photos are processed by the local Java backend and are not saved by the application.
          </p>
        </div>
        <span className="privacy-card-tag">Local processing</span>
      </section>
    </section>
  );
}
