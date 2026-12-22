import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';

export default function InterviewerHome() {
  const { user } = useAuth();

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <h1 className="page-title">Interviewer Dashboard</h1>
          <p className="page-subtitle">Welcome, {user?.name}. Manage availability slots, interviews, and feedback.</p>
        </div>
      </div>
      <div className="card">
        <p className="page-subtitle">
          Availability slot creator, assigned candidates, AI questions, and feedback form will be wired here next.
        </p>
      </div>
    </AppShell>
  );
}
