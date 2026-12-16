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

  useEffect(() => {
    let active = true;
    getTools()
      .then((response) => active && setTools(response.tools))
      .catch(() => active && setLoadFailed(true));
    return () => {
      active = false;
    };
  }, []);

  return (
    <section className="space-y-8">
      <div className="space-y-2">
        <p className="text-sm font-semibold uppercase tracking-wide text-indigo-700">
          Productivity toolbox
        </p>
        <h1 className="text-3xl font-bold tracking-tight sm:text-4xl">
          Make everyday tasks simpler
        </h1>
        <p className="max-w-2xl text-slate-600">
          Choose a tool from your local OC Work Done dashboard.
        </p>
      </div>

      {loadFailed && (
        <p
          role="alert"
          className="rounded-lg border border-amber-300 bg-amber-50 p-4 text-amber-950"
        >
          Tool information could not be loaded. Check that the local backend is running.
        </p>
      )}
      {tools === null && !loadFailed && <p className="text-slate-600">Loading tools…</p>}
      {tools !== null && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {tools.map((tool) => {
            const ui = isKnownToolId(tool.id) ? toolUiRegistry[tool.id] : undefined;
            const route = ui?.route ?? tool.route;
            const isAvailable = tool.availability === 'AVAILABLE' && ui !== undefined;
            return (
              <article
                key={tool.id}
                className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm"
              >
                <p className="text-xs font-semibold uppercase tracking-wide text-indigo-700">
                  {tool.category} ·{' '}
                  {tool.availability === 'COMING_SOON' ? 'Coming soon' : tool.availability}
                </p>
                <h2 className="mt-3 text-lg font-semibold">{tool.displayName}</h2>
                <p className="mt-2 min-h-12 text-sm leading-6 text-slate-600">{tool.description}</p>
                {isAvailable ? (
                  <Link className="mt-5 inline-block font-semibold text-indigo-700" to={route}>
                    Open tool <span aria-hidden="true">→</span>
                  </Link>
                ) : (
                  <p className="mt-5 text-sm text-slate-500">This tool is not available yet.</p>
                )}
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
}
