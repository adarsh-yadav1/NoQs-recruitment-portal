import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { cancelInterview, listInterviews, updateMeetingLink } from '../../api/interviews';
import { getFeedback } from '../../api/questions';
import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';
import StateBox from '../../components/StateBox';
import StatusBadge from '../../components/StatusBadge';
import { formatDateTime, formatErrorMessage } from '../../components/format';
import type { InterviewStatus } from '../../types/api';

export default function HrInterviews() {
  const { token } = useAuth();
  const queryClient = useQueryClient();
  const [statusFilter, setStatusFilter] = useState<InterviewStatus | ''>('');
  const [selectedFeedbackInterviewId, setSelectedFeedbackInterviewId] = useState<string | null>(null);

  const interviewsQuery = useQuery({
    queryKey: ['hr-interviews', statusFilter],
    queryFn: () => listInterviews(token!, { status: statusFilter, size: 50 }),
    enabled: Boolean(token),
  });

  const feedbackQuery = useQuery({
    queryKey: ['hr-interview-feedback', selectedFeedbackInterviewId],
    queryFn: () => getFeedback(selectedFeedbackInterviewId!, token!),
    enabled: Boolean(token && selectedFeedbackInterviewId),
  });

  const linkMutation = useMutation({
    mutationFn: ({ id, link }: { id: string; link: string }) => updateMeetingLink(id, link, token!),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['hr-interviews'] }),
  });

  const cancelMutation = useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) => cancelInterview(id, reason, token!),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['hr-interviews'] }),
  });

  const items = interviewsQuery.data?.items ?? [];

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <h1 className="page-title">Interview Management &amp; Feedback</h1>
          <p className="page-subtitle">Monitor scheduled interviews, meeting links, and interviewer feedback.</p>
        </div>
        <select
          className="select"
          style={{ width: '190px' }}
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value as InterviewStatus | '')}
        >
          <option value="">All Statuses</option>
          <option value="SCHEDULED">Scheduled</option>
          <option value="COMPLETED">Completed</option>
          <option value="CANCELLED">Cancelled</option>
        </select>
      </div>

      {interviewsQuery.isLoading && <StateBox kind="loading" title="Loading interviews..." />}
      {interviewsQuery.isError && (
        <StateBox
          kind="error"
          title="Could not load interviews"
          description={formatErrorMessage(interviewsQuery.error)}
        />
      )}
      {!interviewsQuery.isLoading && !interviewsQuery.isError && items.length === 0 && (
        <StateBox kind="empty" title="No interviews match this filter" />
      )}

      {items.length > 0 && (
        <div className="card table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Candidate</th>
                <th>Position</th>
                <th>Interviewer</th>
                <th>Time</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {items.map((iv) => (
                <tr key={iv.id}>
                  <td>
                    <strong>{iv.candidate.name}</strong>
                    <div className="muted-note">Round {iv.roundNo}</div>
                  </td>
                  <td>{iv.jobTitle}</td>
                  <td>{iv.interviewer.name}</td>
                  <td>
                    {formatDateTime(iv.startAt)}
                    <div className="muted-note">{iv.meetingLink ? 'Link added' : 'No link yet'}</div>
                  </td>
                  <td>
                    <StatusBadge value={iv.status} />
                  </td>
                  <td>
                    <div className="row">
                      {iv.status === 'SCHEDULED' && (
                        <>
                          <button
                            type="button"
                            className="btn btn--secondary btn--sm"
                            onClick={() => {
                              const link = window.prompt('Meeting URL:', iv.meetingLink ?? 'https://meet.google.com/');
                              if (link !== null) linkMutation.mutate({ id: iv.id, link });
                            }}
                          >
                            Set Link
                          </button>
                          <button
                            type="button"
                            className="btn btn--danger btn--sm"
                            onClick={() => {
                              const reason = window.prompt('Reason for cancelling:') ?? '';
                              if (window.confirm('Cancel this interview?')) {
                                cancelMutation.mutate({ id: iv.id, reason });
                              }
                            }}
                          >
                            Cancel
                          </button>
                        </>
                      )}
                      {iv.status === 'COMPLETED' && (
                        <button
                          type="button"
                          className="btn btn--primary btn--sm"
                          onClick={() => setSelectedFeedbackInterviewId(iv.id)}
                        >
                          View Feedback
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {selectedFeedbackInterviewId && (
        <div className="card stack">
          <div className="row-between">
            <h2>Submitted Interview Feedback</h2>
            <button
              type="button"
              className="btn btn--secondary btn--sm"
              onClick={() => setSelectedFeedbackInterviewId(null)}
            >
              Close
            </button>
          </div>
          {feedbackQuery.isLoading && <StateBox kind="loading" title="Loading feedback..." />}
          {feedbackQuery.isError && (
            <StateBox
              kind="empty"
              title="Feedback not submitted yet"
              description={formatErrorMessage(feedbackQuery.error)}
            />
          )}
          {feedbackQuery.data && (
            <div className="stack">
              <div className="kpi-grid">
                <div className="kpi-card">
                  <div className="kpi-card__label">Technical</div>
                  <div className="kpi-card__value">{feedbackQuery.data.technical}/5</div>
                </div>
                <div className="kpi-card">
                  <div className="kpi-card__label">Communication</div>
                  <div className="kpi-card__value">{feedbackQuery.data.communication}/5</div>
                </div>
                <div className="kpi-card">
                  <div className="kpi-card__label">Problem Solving</div>
                  <div className="kpi-card__value">{feedbackQuery.data.problemSolving}/5</div>
                </div>
                <div className="kpi-card">
                  <div className="kpi-card__label">Subject Knowledge</div>
                  <div className="kpi-card__value">{feedbackQuery.data.subjectKnowledge}/5</div>
                </div>
                <div className="kpi-card">
                  <div className="kpi-card__label">Overall</div>
                  <div className="kpi-card__value">{feedbackQuery.data.overall}/5</div>
                </div>
              </div>
              <div className="row">
                <strong>Recommendation:</strong>
                <StatusBadge value={feedbackQuery.data.recommendation} />
              </div>
              <div>
                <strong>Strengths:</strong> {feedbackQuery.data.strengths}
              </div>
              <div>
                <strong>Weaknesses:</strong> {feedbackQuery.data.weaknesses}
              </div>
              {feedbackQuery.data.notes && (
                <div>
                  <strong>Notes:</strong> {feedbackQuery.data.notes}
                </div>
              )}
            </div>
          )}
        </div>
      )}
    </AppShell>
  );
}
