import { Link } from 'react-router-dom';

export function NotFoundPage() {
  return (
    <section className="space-y-4">
      <p className="text-sm font-semibold uppercase tracking-wide text-indigo-700">404</p>
      <h1 className="text-3xl font-bold tracking-tight">Page not found</h1>
      <p className="text-slate-600">That page is not part of OC Work Done.</p>
      <Link className="inline-block font-semibold text-indigo-700" to="/">
        Go to dashboard
      </Link>
    </section>
  );
}
