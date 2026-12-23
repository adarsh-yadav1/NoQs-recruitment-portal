import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { cancelInterview, listInterviews } from '../../api/interviews';
import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';
import StateBox from '../../components/StateBox';
import StatusBadge from '../../components/StatusBadge';
import { formatDateTime, formatErrorMessage, isWithin24Hours } from '../../components/format';

export default function CandidateInterviews() {
  const { token } = useAuth();
  const queryClient = useQueryClient();

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['interviews', 'candidate'],
    queryFn: () => listInterviews(token!),
    enabled: Boolean(token),
  });

  const cancelMutation = useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) => cancelInterview(id, reason, token!),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['interviews'] });
      queryClient.invalidateQueries({ queryKey: ['my-applications'] });
    },
  });

  const interviews = data?.items ?? [];

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <h1 className="page-title">My Interviews</h1>
          <p className="page-subtitle">View scheduled rounds, meeting links, or reschedule open bookings.</p>
        </div>
      </div>

      {cancelMutation.isError && (
        <div className="alert alert--error" role="alert">
          {formatErrorMessage(cancelMutation.error)}
        </div>
      )}

      {isLoading && <StateBox kind="loading" title="Loading your interviews..." />}

      {isError && (
        <StateBox
          kind="error"
          title="Could not load interviews"
          description={formatErrorMessage(error)}
          actionLabel="Retry"
          onAction={() => refetch()}
        />
      )}

      {!isLoading && !isError && interviews.length === 0 && (
        <StateBox
          kind="empty"
          title="No interviews scheduled"
          description="Once HR shortlists your application and assigns an interviewer, you can book a slot from My Applications."
        />
      )}

      {!isLoading && !isError && interviews.length > 0 && (
        <div className="stack">
          {interviews.map((iv) => {
            const locked = isWithin24Hours(iv.startAt);
            const isScheduled = iv.status === 'SCHEDULED';
            return (
              <div key={iv.id} className="card stack">
                <div className="row-between">
                  <div>
                    <h3>
                      {iv.jobTitle} &middot; Round {iv.roundNo}
                    </h3>
                    <p className="page-subtitle">
                      {formatDateTime(iv.startAt)} ({iv.durationMinutes} min) &middot; Interviewer:{' '}
                      {iv.interviewer.name}
                    </p>
                  </div>
                  <StatusBadge value={iv.status} />
                </div>

                <div>
                  <strong>Meeting Link: </strong>
                  {iv.meetingLink ? (
                    <a href={iv.meetingLink} target="_blank" rel="noreferrer">
                      {iv.meetingLink}
                    </a>
                  ) : (
                    <span className="muted-note">Will be added before the interview</span>
                  )}
                </div>

                {isScheduled && (
                  <div className="row-between">
                    <div className="row">
                      {locked ? (
                        <>
                          <button type="button" className="btn btn--secondary btn--sm" disabled>
                            Reschedule
                          </button>
                          <button type="button" className="btn btn--secondary btn--sm" disabled>
                            Cancel
                          </button>
                        </>
                      ) : (
                        <>
                          <Link
                            to={`/candidate/book/${iv.applicationId}?reschedule=${iv.id}`}
                            className="btn btn--secondary btn--sm"
                          >
                            Reschedule
                          </Link>
                          <button
                            type="button"
                            className="btn btn--danger btn--sm"
                            disabled={cancelMutation.isPending}
                            onClick={() => {
                              const reason = window.prompt('Optional reason for cancelling:') ?? '';
                              if (window.confirm('Cancel this interview?')) {
                                cancelMutation.mutate({ id: iv.id, reason });
                              }
                            }}
                          >
                            Cancel
                          </button>
                        </>
                      )}
                    </div>
                    {locked && (
                      <span className="muted-note">
                        Reschedule and cancel are locked within 24 hours of start time.
                      </span>
                    )}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </AppShell>
  );
}
