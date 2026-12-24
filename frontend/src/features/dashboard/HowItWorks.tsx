const steps = [
  {
    number: '01',
    title: 'Choose a Tool',
    text: 'Select the productivity tool you need.',
    icon: '↗',
  },
  {
    number: '02',
    title: 'Add Your Input',
    text: 'Upload your files or enter the required information.',
    icon: '＋',
  },
  {
    number: '03',
    title: 'Get Work Done',
    text: 'Review the generated result and use the available output actions.',
    icon: '✓',
  },
];

export function HowItWorks() {
  return (
    <section aria-labelledby="how-title" className="how-section" id="how-it-works">
      <div className="section-heading section-heading-centered">
        <p className="eyebrow">A simpler way to work</p>
        <h2 id="how-title">How it works</h2>
        <p>Three clear steps from a small task to a finished result.</p>
      </div>
      <ol className="steps-grid">
        {steps.map((step) => (
          <li className="step-card" key={step.number}>
            <span className="step-number">{step.number}</span>
            <span aria-hidden="true" className="step-icon">
              {step.icon}
            </span>
            <h3>{step.title}</h3>
            <p>{step.text}</p>
          </li>
        ))}
      </ol>
    </section>
  );
}
