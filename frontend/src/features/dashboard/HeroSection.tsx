export function HeroSection() {
  return (
    <section aria-labelledby="hero-title" className="dashboard-hero">
      <div className="hero-copy">
        <p className="eyebrow">Your Everyday Productivity Toolbox</p>
        <h1 id="hero-title">Stop Doing Repetitive Work.</h1>
        <p className="hero-description">Smart tools that turn minutes of work into a few clicks.</p>
        <div className="hero-actions">
          <a className="button-pill button-dark" href="#tools">
            Explore All Tools <span aria-hidden="true">↗</span>
          </a>
        </div>
      </div>
    </section>
  );
}
