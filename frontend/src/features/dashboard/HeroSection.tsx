import { HeroIllustration } from './HeroIllustration';

export function HeroSection() {
  return (
    <section aria-labelledby="hero-title" className="dashboard-hero">
      <div className="hero-copy">
        <p className="eyebrow">
          <span /> Your Everyday Productivity Toolbox
        </p>
        <h1 id="hero-title">
          Stop Doing
          <br className="desktop-break" /> Repetitive Work.
        </h1>
        <p className="hero-description">
          Smart tools that turn minutes of work into a few clicks. Upload your files, automate
          repetitive tasks, and get things done faster.
        </p>
        <div className="hero-actions">
          <a className="button-pill button-dark" href="#tools">
            Explore Tools <span aria-hidden="true">↗</span>
          </a>
          <a className="button-pill button-light" href="#how-it-works">
            How It Works <span aria-hidden="true">↓</span>
          </a>
        </div>
        <p className="hero-note">
          <span aria-hidden="true">✳</span> Start with a simple task. Keep your focus on what
          matters.
        </p>
      </div>
      <HeroIllustration />
    </section>
  );
}
