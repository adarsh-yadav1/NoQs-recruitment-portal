import { useState, type FormEvent } from 'react';
import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';
import { formatErrorMessage } from '../../components/format';

export default function CandidateProfile() {
  const { user, updateProfile } = useAuth();
  const [name, setName] = useState(user?.name ?? '');
  const [phone, setPhone] = useState(user?.profile?.phone ?? '');
  const [linkedinUrl, setLinkedinUrl] = useState(user?.profile?.linkedinUrl ?? '');
  const [portfolioUrl, setPortfolioUrl] = useState(user?.profile?.portfolioUrl ?? '');
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError('');
    setMessage('');
    setSaving(true);
    try {
      await updateProfile({ name, phone, linkedinUrl, portfolioUrl });
      setMessage('Profile updated.');
    } catch (err) {
      setError(formatErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <h1 className="page-title">My Profile</h1>
          <p className="page-subtitle">Keep your contact and portfolio links up to date.</p>
        </div>
      </div>

      <form className="card stack" onSubmit={handleSubmit}>
        {error && <div className="alert alert--error">{error}</div>}
        {message && <div className="alert alert--success">{message}</div>}

        <div className="form-grid">
          <div className="field">
            <label htmlFor="prof-name">Full Name</label>
            <input
              id="prof-name"
              className="input"
              value={name}
              onChange={(e) => setName(e.target.value)}
              required
            />
          </div>
          <div className="field">
            <label>Email</label>
            <input className="input" value={user?.email ?? ''} disabled />
          </div>
          <div className="field">
            <label htmlFor="prof-phone">Phone</label>
            <input
              id="prof-phone"
              className="input"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
            />
          </div>
          <div className="field">
            <label htmlFor="prof-linkedin">LinkedIn URL</label>
            <input
              id="prof-linkedin"
              className="input"
              value={linkedinUrl}
              onChange={(e) => setLinkedinUrl(e.target.value)}
            />
          </div>
          <div className="field form-grid__full">
            <label htmlFor="prof-portfolio">GitHub / Portfolio URL</label>
            <input
              id="prof-portfolio"
              className="input"
              value={portfolioUrl}
              onChange={(e) => setPortfolioUrl(e.target.value)}
            />
          </div>
        </div>

        <div className="row">
          <button type="submit" className="btn btn--primary" disabled={saving}>
            {saving ? 'Saving...' : 'Save Changes'}
          </button>
        </div>
      </form>
    </AppShell>
  );
}
