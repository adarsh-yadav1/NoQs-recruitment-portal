import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { USE_MOCKS } from '../../api/client';
import { roleHomePath, useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';
import { formatErrorMessage } from '../../components/format';

const DEMO_USERS = [
  { label: 'HR / Admin', email: 'hr@noqs.in', password: 'Password@123' },
  { label: 'Interviewer', email: 'ravi@noqs.in', password: 'Password@123' },
  { label: 'Candidate', email: 'asha@example.com', password: 'Password@123' },
];

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: string } | null)?.from;

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const submitCredentials = async (loginEmail: string, loginPassword: string) => {
    setError('');
    setSubmitting(true);
    try {
      const signedInUser = await login({ email: loginEmail, password: loginPassword });
      const target = from && from !== '/login' ? from : roleHomePath(signedInUser.role);
      navigate(target, { replace: true });
    } catch (err) {
      setError(formatErrorMessage(err, 'Invalid email or password'));
    } finally {
      setSubmitting(false);
    }
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    await submitCredentials(email, password);
  };

  return (
    <AppShell>
      <div className="auth-wrap">
        <div className="card auth-card">
          <div>
            <h1 className="page-title">Sign in to HireFlow</h1>
            <p className="page-subtitle">Access your candidate, interviewer, or HR dashboard.</p>
          </div>

          {error && (
            <div className="alert alert--error" role="alert">
              {error}
            </div>
          )}

          <form className="auth-form" onSubmit={handleSubmit}>
            <div className="field">
              <label htmlFor="login-email">Email</label>
              <input
                id="login-email"
                type="email"
                className="input"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
                required
              />
            </div>

            <div className="field">
              <label htmlFor="login-password">Password</label>
              <input
                id="login-password"
                type="password"
                className="input"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter your password"
                required
              />
            </div>

            <button type="submit" className="btn btn--primary" disabled={submitting}>
              {submitting ? 'Signing in...' : 'Sign in'}
            </button>
          </form>

          <div className="auth-links">
            <Link to="/register">Create candidate account</Link>
            <Link to="/forgot-password">Forgot password?</Link>
          </div>

          {USE_MOCKS && (
            <div className="demo-box">
              <span className="demo-box__title">Quick Demo Sign-in</span>
              <div className="demo-actions">
                {DEMO_USERS.map((demo) => (
                  <button
                    key={demo.email}
                    type="button"
                    className="btn btn--secondary btn--sm"
                    disabled={submitting}
                    onClick={() => submitCredentials(demo.email, demo.password)}
                  >
                    {demo.label}
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </AppShell>
  );
}
