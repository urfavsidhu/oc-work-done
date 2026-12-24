import { Link } from 'react-router-dom';
import type { CatalogTool } from './toolCatalog';
import { ToolIcon } from './ToolIcon';

const statusLabel: Record<CatalogTool['status'], string> = {
  available: 'Available',
  'coming-soon': 'Coming Soon',
  beta: 'Beta',
  disabled: 'Unavailable',
};

export function ToolCard({ tool, featured = false }: { tool: CatalogTool; featured?: boolean }) {
  const currentPassportWorkspace = tool.id === 'passport-photo-maker' && tool.route;
  const canOpen = Boolean(tool.route) && tool.status !== 'disabled';

  return (
    <article className={`tool-card ${featured ? 'tool-card-featured' : ''}`}>
      <div className="tool-card-topline">
        <ToolIcon name={tool.icon} />
        <span className={`availability-pill availability-${tool.status}`}>
          {statusLabel[tool.status]}
        </span>
      </div>
      <p className="tool-category">{tool.category}</p>
      <h3 className="tool-card-title">{tool.name}</h3>
      <p className="tool-card-description">{tool.description}</p>
      <div className="tool-card-action">
        {canOpen ? (
          <Link
            aria-label={`Open ${tool.name} workspace`}
            className="tool-card-link"
            to={tool.route!}
          >
            {currentPassportWorkspace ? 'Open workspace' : 'Open tool'}
            <span aria-hidden="true" className="button-arrow">
              ↗
            </span>
          </Link>
        ) : (
          <span className="tool-card-coming">Coming soon</span>
        )}
      </div>
    </article>
  );
}
