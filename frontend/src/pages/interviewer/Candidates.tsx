import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { listApplications } from '../../api/applications';
import { listInterviews } from '../../api/interviews';
import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';
import StateBox from '../../components/StateBox';
import StatusBadge from '../../components/StatusBadge';
import { formatErrorMessage } from '../../components/format';

export default function InterviewerCandidates() {
  const { token } = useAuth();

  const appsQuery = useQuery({
    queryKey: ['interviewer-candidates'],
    queryFn: () => listApplications({ size: 50 }, token!),
    enabled: Boolean(token),
  });

  const interviewsQuery = useQuery({
    queryKey: ['interviewer-interviews'],
    queryFn: () => listInterviews(token!, { size: 50 }),
    enabled: Boolean(token),
  });

  const apps = appsQuery.data?.items ?? [];
  const interviews = interviewsQuery.data?.items ?? [];

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <h1 className="page-title">Assigned Candidates</h1>
          <p className="page-subtitle">Candidates assigned to you by HR for interview rounds.</p>
        </div>
      </div>

      {appsQuery.isLoading && <StateBox kind="loading" title="Loading assigned candidates..." />}
      {appsQuery.isError && (
        <StateBox
          kind="error"
          title="Could not load candidates"
          description={formatErrorMessage(appsQuery.error)}
          actionLabel="Retry"
          onAction={() => appsQuery.refetch()}
        />
      )}
      {!appsQuery.isLoading && !appsQuery.isError && apps.length === 0 && (
        <StateBox kind="empty" title="No candidates assigned to you yet" />
      )}

      {apps.length > 0 && (
        <div className="card table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Candidate</th>
                <th>Job</th>
                <th>Round</th>
                <th>Resume</th>
                <th>Status</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {apps.map((app) => {
                const booked = interviews.find((iv) => iv.applicationId === app.id);
                return (
                  <tr key={app.id}>
                    <td>
                      <strong>{app.candidate.name}</strong>
                      <div className="muted-note">{app.candidate.email}</div>
                    </td>
                    <td>{app.job.title}</td>
                    <td>Round {app.assignedInterviewer?.roundNo ?? 1}</td>
                    <td>{app.resumeFileName ?? 'Uploaded'}</td>
                    <td>
                      <StatusBadge value={app.status} />
                    </td>
                    <td>
                      {booked ? (
                        <Link to={`/interviewer/interviews/${booked.id}`} className="btn btn--primary btn--sm">
                          Open Workspace
                        </Link>
                      ) : (
                        <span className="muted-note">Awaiting slot booking</span>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </AppShell>
  );
}
