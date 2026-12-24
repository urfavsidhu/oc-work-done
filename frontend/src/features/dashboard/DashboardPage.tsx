import { useEffect, useMemo, useState } from 'react';
import { getTools } from '../../api/client';
import type { ToolDescriptor } from '../../api/types';
import { BenefitsSection } from './BenefitsSection';
import { CategoryFilter } from './CategoryFilter';
import { FeaturedTools } from './FeaturedTools';
import { HeroSection } from './HeroSection';
import { ToolCard } from './ToolCard';
import { ToolSearch } from './ToolSearch';
import { mergeBackendTools, toolCatalog } from './toolCatalog';
import { useToolFilter } from './useToolFilter';
import { HowItWorks } from './HowItWorks';

export function DashboardPage() {
  const [backendTools, setBackendTools] = useState<ToolDescriptor[]>([]);
  const catalog = useMemo(() => mergeBackendTools(toolCatalog, backendTools), [backendTools]);
  const { search, setSearch, category, setCategory, results } = useToolFilter(catalog);

  useEffect(() => {
    const controller = new AbortController();
    getTools(controller.signal)
      .then((response) => setBackendTools(response.tools))
      .catch(() => undefined);
    return () => controller.abort();
  }, []);

  return (
    <div className="dashboard-page">
      <HeroSection />

      <section
        aria-label="Search and filter the tool catalog"
        className="catalog-controls"
        id="tools"
      >
        <ToolSearch onChange={setSearch} value={search} />
        <CategoryFilter onChange={setCategory} selected={category} />
      </section>

      <FeaturedTools tools={catalog} />

      <section aria-labelledby="all-tools-title" className="catalog-section">
        <div className="catalog-heading">
          <div className="section-heading">
            <p className="eyebrow">Your toolbox</p>
            <h2 id="all-tools-title">Find the right tool.</h2>
            <p>Browse the collection or search by task, category, or keyword.</p>
          </div>
          <span className="catalog-count">
            {results.length} {results.length === 1 ? 'tool' : 'tools'}
          </span>
        </div>
        {results.length > 0 ? (
          <div aria-live="polite" className="tool-grid">
            {results.map((tool) => (
              <ToolCard key={tool.id} tool={tool} />
            ))}
          </div>
        ) : (
          <div className="empty-state" role="status">
            <span aria-hidden="true">⌕</span>
            <h3>No tools found</h3>
            <p>Try a different search or choose another category.</p>
            <button
              className="button-pill button-light"
              onClick={() => {
                setSearch('');
                setCategory('All Tools');
              }}
              type="button"
            >
              Clear filters
            </button>
          </div>
        )}
      </section>

      <HowItWorks />
      <BenefitsSection />
    </div>
  );
}
