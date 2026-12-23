import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { verifyEmail } from '../../api/auth';
import AppShell from '../../components/AppShell';
import { formatErrorMessage } from '../../components/format';

export default function VerifyEmail() {
  const [searchParams] = useSearchParams();
  const token = searchParams.get('token') ?? '';
  const [status, setStatus] = useState<'loading' | 'done' | 'error'>(token ? 'loading' : 'error');
  const [error, setError] = useState(token ? '' : 'Verification token is missing.');

  useEffect(() => {
    if (!token) return;
    verifyEmail(token)
      .then(() => setStatus('done'))
      .catch((err) => {
        setError(formatErrorMessage(err));
        setStatus('error');
      });
  }, [token]);

  return (
    <AppShell>
      <div className="auth-wrap">
        <div className="card auth-card">
          <h1 className="page-title">Email Verification</h1>
          {status === 'loading' && <p className="page-subtitle">Verifying your email address...</p>}
          {status === 'done' && (
            <div className="alert alert--success">Your email is verified. You can now sign in.</div>
          )}
          {status === 'error' && <div className="alert alert--error">{error}</div>}
          <Link to="/login" className="btn btn--primary">
            Go to Sign In
          </Link>
        </div>
      </div>
    </AppShell>
  );
}
