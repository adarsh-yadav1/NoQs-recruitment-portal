import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { listInterviews } from '../../api/interviews';
import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';
import StateBox from '../../components/StateBox';
import StatusBadge from '../../components/StatusBadge';
import { formatDate, formatErrorMessage, formatTime } from '../../components/format';

export default function InterviewerCalendar() {
  const { token } = useAuth();

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['interviewer-calendar'],
    queryFn: () => listInterviews(token!, { size: 50 }),
    enabled: Boolean(token),
  });

  const sorted = [...(data?.items ?? [])].sort(
    (a, b) => new Date(a.startAt).getTime() - new Date(b.startAt).getTime(),
  );

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <h1 className="page-title">Interview Calendar</h1>
          <p className="page-subtitle">Select any booked interview to open the interview workspace.</p>
        </div>
      </div>

      {isLoading && <StateBox kind="loading" title="Loading calendar..." />}
      {isError && (
        <StateBox
          kind="error"
          title="Could not load calendar"
          description={formatErrorMessage(error)}
          actionLabel="Retry"
          onAction={() => refetch()}
        />
      )}
      {!isLoading && !isError && sorted.length === 0 && (
        <StateBox kind="empty" title="No interviews on your calendar" />
      )}

      {sorted.length > 0 && (
        <div className="jobs-grid">
          {sorted.map((iv) => (
            <div key={iv.id} className="card stack">
              <div className="row-between">
                <strong>{formatDate(iv.startAt)}</strong>
                <StatusBadge value={iv.status} />
              </div>
              <div>
                <h3>{iv.candidate.name}</h3>
                <p className="page-subtitle">
                  {iv.jobTitle} &middot; Round {iv.roundNo}
                </p>
              </div>
              <div className="muted-note">
                {formatTime(iv.startAt)} - {formatTime(iv.endAt)} ({iv.durationMinutes} min)
              </div>
              <Link to={`/interviewer/interviews/${iv.id}`} className="btn btn--primary btn--sm">
                Open Workspace
              </Link>
            </div>
          ))}
        </div>
      )}
    </AppShell>
  );
}
