export function ToolSearch({
  value,
  onChange,
}: {
  value: string;
  onChange: (value: string) => void;
}) {
  return (
    <label className="tool-search">
      <span aria-hidden="true" className="search-icon">
        <svg fill="none" viewBox="0 0 24 24">
          <circle cx="10.8" cy="10.8" r="6.8" />
          <path d="m16 16 4.3 4.3" />
        </svg>
      </span>
      <span className="sr-only">Find a tool by name, description, category, or keyword</span>
      <input
        autoComplete="off"
        onChange={(event) => onChange(event.target.value)}
        placeholder="Find a tool..."
        type="search"
        value={value}
      />
      {value && (
        <button
          aria-label="Clear search"
          className="search-clear"
          onClick={() => onChange('')}
          type="button"
        >
          Clear
        </button>
      )}
    </label>
  );
}
