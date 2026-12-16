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
    <section className="space-y-8">
      <div className="max-w-3xl">
        <p className="eyebrow">Your local workspace</p>
        <h1 className="mt-3 text-3xl font-bold tracking-tight text-white sm:text-4xl">
          Everyday tasks, made simpler.
        </h1>
        <p className="mt-3 max-w-2xl text-base leading-7 text-slate-400">
          A focused set of practical tools that run on your device. Start with the passport photo
          workspace.
        </p>
      </div>

      {loadFailed && (
        <div role="alert" className="panel flex flex-wrap items-center justify-between gap-4 p-4">
          <div>
            <p className="font-semibold text-amber-200">Tool information could not be loaded.</p>
            <p className="mt-1 text-sm text-slate-400">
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
        <p aria-live="polite" className="panel animate-pulse p-5 text-sm text-slate-400">
          Loading your tools…
        </p>
      )}
      {tools !== null && (
        <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
          {tools.map((tool) => {
            const ui = isKnownToolId(tool.id) ? toolUiRegistry[tool.id] : undefined;
            const route = ui?.route ?? tool.route;
            const available = tool.availability === 'AVAILABLE';
            const canOpen = Boolean(ui && tool.availability !== 'UNAVAILABLE');
            return (
              <article key={tool.id} className="panel flex min-h-[280px] flex-col p-5 sm:p-6">
                <div className="flex items-start justify-between gap-3">
                  <span
                    className="grid size-12 place-items-center rounded-xl border border-blue-400/25 bg-blue-500/10 text-xl text-blue-200"
                    aria-hidden="true"
                  >
                    ▣
                  </span>
                  <span
                    className={`rounded-full border px-2.5 py-1 text-xs font-semibold ${available ? 'border-emerald-500/30 bg-emerald-500/10 text-emerald-200' : 'border-amber-500/30 bg-amber-500/10 text-amber-200'}`}
                  >
                    {tool.availability === 'COMING_SOON'
                      ? 'Coming soon'
                      : tool.availability === 'AVAILABLE'
                        ? 'Available'
                        : 'Unavailable'}
                  </span>
                </div>
                <p className="mt-5 text-xs font-semibold uppercase tracking-wider text-blue-200">
                  {tool.category}
                </p>
                <h2 className="mt-2 text-xl font-bold text-white">{tool.displayName}</h2>
                <p className="mt-2 text-sm leading-6 text-slate-400">{tool.description}</p>
                <div className="mt-auto pt-6">
                  {canOpen ? (
                    <Link className="btn-primary w-full sm:w-auto" to={route}>
                      Open workspace <span aria-hidden="true">→</span>
                    </Link>
                  ) : (
                    <p className="text-sm text-slate-500">
                      {ui
                        ? 'This tool is unavailable.'
                        : 'No workspace is registered for this tool.'}
                    </p>
                  )}
                  {tool.availability === 'COMING_SOON' && ui && (
                    <p className="mt-3 text-xs leading-5 text-slate-500">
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

      <section className="panel-soft flex flex-col gap-3 p-5 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="font-semibold text-slate-100">Private by default</h2>
          <p className="mt-1 text-sm text-slate-400">
            Photos are processed by the local Java backend and are not saved by the application.
          </p>
        </div>
        <span className="w-fit rounded-full border border-slate-600 px-3 py-1 text-xs font-medium text-slate-300">
          Local processing
        </span>
      </section>
    </section>
  );
}
