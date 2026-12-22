import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';

export default function CandidateHome() {
  const { user } = useAuth();

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <h1 className="page-title">My Applications</h1>
          <p className="page-subtitle">Welcome, {user?.name}. Track applications and book interview slots.</p>
        </div>
        <Link to="/jobs" className="btn btn--primary btn--sm">
          Browse Open Jobs
        </Link>
      </div>
      <div className="card">
        <p className="page-subtitle">
          Candidate application submission, resume upload, and interview slot booking will be wired here next.
        </p>
      </div>
    </AppShell>
  );
}
