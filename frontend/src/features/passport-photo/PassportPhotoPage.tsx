import { Link } from 'react-router-dom';

export function PassportPhotoPage() {
  return (
    <section className="max-w-2xl space-y-4">
      <p className="text-sm font-semibold uppercase tracking-wide text-indigo-700">Planned tool</p>
      <h1 className="text-3xl font-bold tracking-tight">Passport Photo Maker</h1>
      <p className="leading-7 text-slate-600">
        This tool is not implemented yet. Photo upload, cropping, background changes, and sheet
        generation are not available in this foundation release.
      </p>
      <Link className="inline-block font-semibold text-indigo-700" to="/">
        Return to dashboard
      </Link>
    </section>
  );
}
