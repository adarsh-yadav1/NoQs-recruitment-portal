import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';

export default function HrHome() {
  const { user } = useAuth();

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <h1 className="page-title">HR Overview</h1>
          <p className="page-subtitle">Signed in as {user?.name}. Manage openings, AI screening, and interviewers.</p>
        </div>
      </div>
      <div className="card">
        <p className="page-subtitle">
          HR job management, application screening, interviewer assignment, and analytics views will be wired here next.
        </p>
      </div>
    </AppShell>
  );
}
