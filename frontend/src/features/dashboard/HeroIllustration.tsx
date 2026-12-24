export function HeroIllustration() {
  return (
    <div aria-hidden="true" className="hero-illustration">
      <svg className="workflow-lines" fill="none" viewBox="0 0 480 390">
        <path d="M100 104C157 104 153 184 224 184s74-71 144-71" />
        <path d="M238 207c55 0 55 78 128 78" />
        <circle cx="100" cy="104" r="4" />
        <circle cx="368" cy="113" r="4" />
        <circle cx="366" cy="285" r="4" />
      </svg>
      <div className="workflow-card upload-visual">
        <span className="visual-icon">
          <span>↑</span>
        </span>
        <span>
          <b>Upload a file</b>
          <small>Choose what to work on</small>
        </span>
        <span className="visual-more">···</span>
      </div>
      <div className="workflow-card process-visual">
        <span className="visual-icon visual-icon-dark">
          <span>✳</span>
        </span>
        <span>
          <b>Process</b>
          <small>Let the tool do the busywork</small>
        </span>
        <span className="visual-check">✓</span>
      </div>
      <div className="workflow-card document-visual">
        <span className="mini-document">
          <i />
          <i />
          <i />
        </span>
        <span>
          <b>Ready to review</b>
          <small>Preview your result</small>
        </span>
      </div>
      <div className="sheet-visual">
        <span className="sheet-caption">A4 PREVIEW</span>
        <div className="sheet-grid">
          {Array.from({ length: 6 }, (_, index) => (
            <i key={index} />
          ))}
        </div>
      </div>
      <div className="completion-visual">
        <span>✓</span> Task complete
      </div>
      <span className="float-dot float-dot-one" />
      <span className="float-dot float-dot-two" />
    </div>
  );
}
