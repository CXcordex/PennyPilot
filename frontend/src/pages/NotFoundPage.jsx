import { Link } from 'react-router-dom';
import BrandLogo from '../components/common/BrandLogo';

export default function NotFoundPage() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-slate-50 px-4 text-center">
      <BrandLogo dark />
      <h1 className="mt-8 text-6xl font-extrabold text-slate-900">404</h1>
      <p className="mt-2 text-base text-slate-600">
        The page you&apos;re looking for doesn&apos;t exist or has been moved.
      </p>
      <Link
        to="/dashboard"
        className="mt-6 rounded-xl bg-emerald-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-emerald-700"
      >
        Back to Dashboard
      </Link>
    </div>
  );
}
