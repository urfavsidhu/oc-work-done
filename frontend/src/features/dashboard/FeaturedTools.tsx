import { featuredToolIds, type CatalogTool } from './toolCatalog';
import { ToolCard } from './ToolCard';

export function FeaturedTools({ tools }: { tools: readonly CatalogTool[] }) {
  return (
    <section aria-labelledby="featured-title" className="featured-section">
      <div className="section-heading">
        <p className="eyebrow">A good place to start</p>
        <h2 id="featured-title">Tools That Work for You, Not Against You.</h2>
        <p>Simple tools designed to make everyday tasks faster and easier.</p>
      </div>
      <div className="featured-grid">
        {featuredToolIds
          .map((id) => tools.find((tool) => tool.id === id))
          .filter((tool): tool is CatalogTool => tool !== undefined)
          .map((tool) => (
            <ToolCard featured={tool.id === 'passport-photo-maker'} key={tool.id} tool={tool} />
          ))}
      </div>
    </section>
  );
}
