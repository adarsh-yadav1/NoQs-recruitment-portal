import { useEffect, useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { completeInterview, getInterview, updateMeetingLink } from '../../api/interviews';
import {
  addQuestion,
  generateQuestions,
  getFeedback,
  listQuestions,
  submitFeedback,
  toggleQuestionCompleted,
} from '../../api/questions';
import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';
import StateBox from '../../components/StateBox';
import StatusBadge from '../../components/StatusBadge';
import { formatDateTime, formatErrorMessage } from '../../components/format';
import type { QuestionCategory, Recommendation } from '../../types/api';

const CATEGORIES: QuestionCategory[] = [
  'TECHNICAL',
  'PROJECT',
  'EXPERIENCE',
  'PROBLEM_SOLVING',
  'BEHAVIOURAL',
];

export default function InterviewWorkspace() {
  const { id = '' } = useParams();
  const { token } = useAuth();
  const queryClient = useQueryClient();

  const [meetingLink, setMeetingLink] = useState('');
  const [newCategory, setNewCategory] = useState<QuestionCategory>('TECHNICAL');
  const [newQuestionText, setNewQuestionText] = useState('');

  const [technical, setTechnical] = useState(4);
  const [communication, setCommunication] = useState(4);
  const [problemSolving, setProblemSolving] = useState(4);
  const [subjectKnowledge, setSubjectKnowledge] = useState(4);
  const [overall, setOverall] = useState(4);
  const [strengths, setStrengths] = useState('');
  const [weaknesses, setWeaknesses] = useState('');
  const [recommendation, setRecommendation] = useState<Recommendation>('SELECT');
  const [notes, setNotes] = useState('');
  const [banner, setBanner] = useState('');
  const [errorMsg, setErrorMsg] = useState('');

  const interviewQuery = useQuery({
    queryKey: ['interview-detail', id],
    queryFn: () => getInterview(id, token!),
    enabled: Boolean(token && id),
  });

  useEffect(() => {
    if (interviewQuery.data?.meetingLink) {
      setMeetingLink(interviewQuery.data.meetingLink);
    }
  }, [interviewQuery.data?.meetingLink]);

  const questionsQuery = useQuery({
    queryKey: ['interview-questions', id],
    queryFn: () => listQuestions(id, token!),
    enabled: Boolean(token && id),
  });

  const feedbackQuery = useQuery({
    queryKey: ['interview-feedback', id],
    queryFn: () => getFeedback(id, token!),
    enabled: Boolean(token && id && interviewQuery.data?.status === 'COMPLETED'),
    retry: false,
  });

  const linkMutation = useMutation({
    mutationFn: () => updateMeetingLink(id, meetingLink, token!),
    onSuccess: () => {
      setErrorMsg('');
      setBanner('Meeting link saved.');
      queryClient.invalidateQueries({ queryKey: ['interview-detail', id] });
    },
    onError: (err) => setErrorMsg(formatErrorMessage(err)),
  });

  const completeMutation = useMutation({
    mutationFn: () => completeInterview(id, token!),
    onSuccess: () => {
      setErrorMsg('');
      setBanner('Interview marked as completed. Feedback form is now open.');
      queryClient.invalidateQueries({ queryKey: ['interview-detail', id] });
      queryClient.invalidateQueries({ queryKey: ['interviewer-interviews'] });
    },
    onError: (err) => setErrorMsg(formatErrorMessage(err)),
  });

  const generateMutation = useMutation({
    mutationFn: () => generateQuestions(id, token!),
    onSuccess: () => {
      setErrorMsg('');
      setBanner('AI questions generated.');
      queryClient.invalidateQueries({ queryKey: ['interview-questions', id] });
    },
    onError: (err) => setErrorMsg(formatErrorMessage(err)),
  });

  const addQuestionMutation = useMutation({
    mutationFn: () => addQuestion(id, newCategory, newQuestionText, token!),
    onSuccess: () => {
      setNewQuestionText('');
      queryClient.invalidateQueries({ queryKey: ['interview-questions', id] });
    },
    onError: (err) => setErrorMsg(formatErrorMessage(err)),
  });

  const toggleMutation = useMutation({
    mutationFn: ({ qid, completed }: { qid: string; completed: boolean }) =>
      toggleQuestionCompleted(qid, completed, token!),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['interview-questions', id] }),
  });

  const feedbackMutation = useMutation({
    mutationFn: () =>
      submitFeedback(
        id,
        {
          technical,
          communication,
          problemSolving,
          subjectKnowledge,
          overall,
          strengths,
          weaknesses,
          recommendation,
          notes: notes.trim() || null,
        },
        token!,
      ),
    onSuccess: () => {
      setErrorMsg('');
      setBanner('Feedback submitted.');
      queryClient.invalidateQueries({ queryKey: ['interview-feedback', id] });
    },
    onError: (err) => setErrorMsg(formatErrorMessage(err)),
  });

  const handleAddQuestion = (e: FormEvent) => {
    e.preventDefault();
    if (!newQuestionText.trim()) return;
    addQuestionMutation.mutate();
  };

  const handleFeedbackSubmit = (e: FormEvent) => {
    e.preventDefault();
    setErrorMsg('');
    if (!strengths.trim() || !weaknesses.trim()) {
      setErrorMsg('Please fill in both strengths and weaknesses.');
      return;
    }
    feedbackMutation.mutate();
  };

  const iv = interviewQuery.data;
  const questions = questionsQuery.data ?? [];
  const existingFeedback = feedbackQuery.data;

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <Link to="/interviewer">&larr; Back to Dashboard</Link>
          <h1 className="page-title">
            {iv ? `${iv.candidate.name} — ${iv.jobTitle}` : 'Interview Workspace'}
          </h1>
          {iv && (
            <p className="page-subtitle">
              Round {iv.roundNo} &middot; {formatDateTime(iv.startAt)} ({iv.durationMinutes} min)
            </p>
          )}
        </div>
        {iv && <StatusBadge value={iv.status} />}
      </div>

      {errorMsg && <div className="alert alert--error">{errorMsg}</div>}
      {banner && <div className="alert alert--success">{banner}</div>}

      {interviewQuery.isLoading && <StateBox kind="loading" title="Loading workspace..." />}
      {interviewQuery.isError && (
        <StateBox kind="error" title="Could not load interview" description={formatErrorMessage(interviewQuery.error)} />
      )}

      {iv && (
        <div className="two-col">
          <div className="stack">
            <div className="card stack">
              <h2>Session Controls</h2>
              <div className="field">
                <label htmlFor="ws-link">Meeting Link</label>
                <div className="row">
                  <input
                    id="ws-link"
                    className="input"
                    style={{ flex: 1 }}
                    value={meetingLink}
                    onChange={(e) => setMeetingLink(e.target.value)}
                    placeholder="https://meet.google.com/..."
                  />
                  <button
                    type="button"
                    className="btn btn--secondary btn--sm"
                    disabled={linkMutation.isPending}
                    onClick={() => linkMutation.mutate()}
                  >
                    Save Link
                  </button>
                </div>
              </div>

              {iv.status === 'SCHEDULED' && (
                <div className="row">
                  <button
                    type="button"
                    className="btn btn--primary"
                    disabled={completeMutation.isPending}
                    onClick={() => completeMutation.mutate()}
                  >
                    {completeMutation.isPending ? 'Updating...' : 'Mark Interview Completed'}
                  </button>
                </div>
              )}
            </div>

            <div className="card stack">
              <div className="row-between">
                <h2>Interview Questions</h2>
                <button
                  type="button"
                  className="btn btn--secondary btn--sm"
                  disabled={generateMutation.isPending}
                  onClick={() => generateMutation.mutate()}
                >
                  {generateMutation.isPending ? 'Generating...' : 'Generate AI Questions'}
                </button>
              </div>

              {questions.length === 0 ? (
                <StateBox
                  kind="empty"
                  title="No questions yet"
                  description="Click Generate AI Questions or add your own below."
                />
              ) : (
                <div>
                  {questions.map((q) => (
                    <div key={q.id} className="question-item">
                      <input
                        type="checkbox"
                        checked={q.completed}
                        onChange={(e) =>
                          toggleMutation.mutate({ qid: q.id, completed: e.target.checked })
                        }
                      />
                      <div style={{ flex: 1 }}>
                        <div className="row">
                          <span className="skill-chip">{q.category}</span>
                          <span className="muted-note">{q.source}</span>
                        </div>
                        <p style={{ textDecoration: q.completed ? 'line-through' : 'none' }}>{q.text}</p>
                      </div>
                    </div>
                  ))}
                </div>
              )}

              <form className="stack" onSubmit={handleAddQuestion}>
                <div className="row">
                  <select
                    className="select"
                    style={{ width: '180px' }}
                    value={newCategory}
                    onChange={(e) => setNewCategory(e.target.value as QuestionCategory)}
                  >
                    {CATEGORIES.map((cat) => (
                      <option key={cat} value={cat}>
                        {cat}
                      </option>
                    ))}
                  </select>
                  <input
                    className="input"
                    style={{ flex: 1 }}
                    placeholder="Add custom question..."
                    value={newQuestionText}
                    onChange={(e) => setNewQuestionText(e.target.value)}
                  />
                  <button type="submit" className="btn btn--secondary btn--sm" disabled={addQuestionMutation.isPending}>
                    + Add
                  </button>
                </div>
              </form>
            </div>
          </div>

          <div className="card stack">
            <h2>Evaluation &amp; Feedback</h2>
            {iv.status !== 'COMPLETED' ? (
              <StateBox
                kind="empty"
                title="Feedback locked until completion"
                description="Click 'Mark Interview Completed' once the interview finishes to submit evaluation."
              />
            ) : existingFeedback ? (
              <div className="stack">
                <div className="alert alert--success">Feedback submitted (final).</div>
                <div className="kpi-grid">
                  <div className="kpi-card">
                    <div className="kpi-card__label">Technical</div>
                    <div className="kpi-card__value">{existingFeedback.technical}/5</div>
                  </div>
                  <div className="kpi-card">
                    <div className="kpi-card__label">Communication</div>
                    <div className="kpi-card__value">{existingFeedback.communication}/5</div>
                  </div>
                  <div className="kpi-card">
                    <div className="kpi-card__label">Problem Solving</div>
                    <div className="kpi-card__value">{existingFeedback.problemSolving}/5</div>
                  </div>
                  <div className="kpi-card">
                    <div className="kpi-card__label">Subject Knowledge</div>
                    <div className="kpi-card__value">{existingFeedback.subjectKnowledge}/5</div>
                  </div>
                  <div className="kpi-card">
                    <div className="kpi-card__label">Overall</div>
                    <div className="kpi-card__value">{existingFeedback.overall}/5</div>
                  </div>
                </div>
                <div className="row">
                  <strong>Recommendation:</strong>
                  <StatusBadge value={existingFeedback.recommendation} />
                </div>
                <p>
                  <strong>Strengths:</strong> {existingFeedback.strengths}
                </p>
                <p>
                  <strong>Weaknesses:</strong> {existingFeedback.weaknesses}
                </p>
                {existingFeedback.notes && (
                  <p>
                    <strong>Notes:</strong> {existingFeedback.notes}
                  </p>
                )}
              </div>
            ) : (
              <form className="stack" onSubmit={handleFeedbackSubmit}>
                <div className="form-grid">
                  {[
                    ['Technical (1-5)', technical, setTechnical],
                    ['Communication (1-5)', communication, setCommunication],
                    ['Problem Solving (1-5)', problemSolving, setProblemSolving],
                    ['Subject Knowledge (1-5)', subjectKnowledge, setSubjectKnowledge],
                    ['Overall Rating (1-5)', overall, setOverall],
                  ].map(([label, val, setter]) => (
                    <div key={label as string} className="field">
                      <label>{label as string}</label>
                      <select
                        className="select"
                        value={val as number}
                        onChange={(e) => (setter as (n: number) => void)(Number(e.target.value))}
                      >
                        {[1, 2, 3, 4, 5].map((score) => (
                          <option key={score} value={score}>
                            {score}
                          </option>
                        ))}
                      </select>
                    </div>
                  ))}

                  <div className="field">
                    <label htmlFor="fb-rec">Recommendation</label>
                    <select
                      id="fb-rec"
                      className="select"
                      value={recommendation}
                      onChange={(e) => setRecommendation(e.target.value as Recommendation)}
                    >
                      <option value="SELECT">SELECT</option>
                      <option value="HOLD">HOLD</option>
                      <option value="REJECT">REJECT</option>
                    </select>
                  </div>
                </div>

                <div className="field">
                  <label htmlFor="fb-strengths">Strengths *</label>
                  <textarea
                    id="fb-strengths"
                    className="textarea"
                    value={strengths}
                    onChange={(e) => setStrengths(e.target.value)}
                    required
                  />
                </div>

                <div className="field">
                  <label htmlFor="fb-weaknesses">Areas for Improvement / Weaknesses *</label>
                  <textarea
                    id="fb-weaknesses"
                    className="textarea"
                    value={weaknesses}
                    onChange={(e) => setWeaknesses(e.target.value)}
                    required
                  />
                </div>

                <div className="field">
                  <label htmlFor="fb-notes">Additional Notes</label>
                  <textarea
                    id="fb-notes"
                    className="textarea"
                    value={notes}
                    onChange={(e) => setNotes(e.target.value)}
                  />
                </div>

                <button type="submit" className="btn btn--primary" disabled={feedbackMutation.isPending}>
                  {feedbackMutation.isPending ? 'Submitting...' : 'Submit Final Feedback'}
                </button>
              </form>
            )}
          </div>
        </div>
      )}
    </AppShell>
  );
}
