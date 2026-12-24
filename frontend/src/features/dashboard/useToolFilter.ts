import { useMemo, useState } from 'react';
import { filterTools, type CatalogTool, type ToolCategoryFilter } from './toolCatalog';

export function useToolFilter(tools: readonly CatalogTool[]) {
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState<ToolCategoryFilter>('All Tools');
  const results = useMemo(() => filterTools(tools, search, category), [category, search, tools]);
  return { search, setSearch, category, setCategory, results };
}
