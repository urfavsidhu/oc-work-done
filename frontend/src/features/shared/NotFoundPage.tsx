import { Link } from 'react-router-dom';

export function NotFoundPage() {
  return (
    <section className="panel mx-auto max-w-xl space-y-4 p-6 sm:p-8">
      <p className="eyebrow">404 Â· Not found</p>
      <h1 className="text-3xl font-bold tracking-tight text-white">This page isnâ€™t here</h1>
      <p className="leading-6 text-neutral-600">
        Return to your OC Work Done dashboard to choose a workspace.
      </p>
      <Link className="btn-primary" to="/">
        Go to dashboard
      </Link>
    </section>
  );
}
