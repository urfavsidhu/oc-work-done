import { categories, type ToolCategoryFilter } from './toolCatalog';

export function CategoryFilter({
  selected,
  onChange,
}: {
  selected: ToolCategoryFilter;
  onChange: (category: ToolCategoryFilter) => void;
}) {
  return (
    <div aria-label="Filter tools by category" className="category-list" role="group">
      {categories.map((category) => (
        <button
          aria-pressed={selected === category}
          className={`category-pill ${selected === category ? 'category-pill-active' : ''}`}
          key={category}
          onClick={() => onChange(category)}
          type="button"
        >
          {category}
        </button>
      ))}
    </div>
  );
}
