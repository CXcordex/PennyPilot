import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { CheckCircle2, XCircle } from 'lucide-react';
import BrandLogo from '../components/common/BrandLogo';
import { authApi } from '../services/endpoints';
import { extractErrorMessage } from '../utils/formatters';

export default function VerifyEmailPage() {
  const [searchParams] = useSearchParams();
  const token = searchParams.get('token');
  const [status, setStatus] = useState(token ? 'loading' : 'error');
  const [message, setMessage] = useState(
    token ? 'Verifying your email address...' : 'Missing verification token.'
  );

  useEffect(() => {
    if (!token) return;
    authApi
      .verifyEmail(token)
      .then((res) => {
        setStatus('success');
        setMessage(res.message || 'Email verified successfully.');
      })
      .catch((err) => {
        setStatus('error');
        setMessage(extractErrorMessage(err, 'Verification failed or token expired.'));
      });
  }, [token]);

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4">
      <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-8 text-center shadow-sm">
        <div className="mb-6 flex justify-center">
          <BrandLogo dark />
        </div>

        {status === 'loading' && (
          <div className="mx-auto mb-4 h-10 w-10 animate-spin rounded-full border-4 border-emerald-500 border-t-transparent" />
        )}
        {status === 'success' && (
          <CheckCircle2 className="mx-auto mb-4 h-12 w-12 text-emerald-600" />
        )}
        {status === 'error' && <XCircle className="mx-auto mb-4 h-12 w-12 text-rose-600" />}

        <h1 className="text-xl font-bold text-slate-900">Email Verification</h1>
        <p className="mt-2 text-sm text-slate-600">{message}</p>

        <Link
          to="/dashboard"
          className="mt-6 inline-block rounded-xl bg-emerald-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-emerald-700"
        >
          Go to Dashboard
        </Link>
      </div>
    </div>
  );
}
