const benefits = [
  {
    title: 'Less Manual Work',
    text: 'Focused tools are designed to take repeated steps off your hands.',
    icon: '↗',
  },
  {
    title: 'Simple to Use',
    text: 'Clear inputs and previews keep each task easy to follow.',
    icon: '○',
  },
  {
    title: 'Privacy-Conscious Design',
    text: 'When run locally, Passport Photo processing uses the local Java API.',
    icon: '⌑',
  },
  {
    title: 'Built to Grow',
    text: 'Independent feature modules make room for more tools over time.',
    icon: '＋',
  },
];

export function BenefitsSection() {
  return (
    <section aria-labelledby="benefits-title" className="benefits-section">
      <div className="section-heading">
        <p className="eyebrow">Made for everyday momentum</p>
        <h2 id="benefits-title">Small tasks, less friction.</h2>
      </div>
      <div className="benefits-grid">
        {benefits.map((benefit) => (
          <article className="benefit-card" key={benefit.title}>
            <span aria-hidden="true" className="benefit-icon">
              {benefit.icon}
            </span>
            <h3>{benefit.title}</h3>
            <p>{benefit.text}</p>
          </article>
        ))}
      </div>
    </section>
  );
}
