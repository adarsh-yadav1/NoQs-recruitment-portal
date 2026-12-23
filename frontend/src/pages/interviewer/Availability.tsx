import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { createSlots, deleteSlot, listSlots } from '../../api/interviews';
import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';
import StateBox from '../../components/StateBox';
import StatusBadge from '../../components/StatusBadge';
import { formatDate, formatErrorMessage, formatTime } from '../../components/format';

function defaultTomorrowDate(): string {
  const d = new Date(Date.now() + 24 * 3600_000);
  return d.toISOString().slice(0, 10);
}

export default function InterviewerAvailability() {
  const { token } = useAuth();
  const queryClient = useQueryClient();

  const [date, setDate] = useState(defaultTomorrowDate);
  const [fromTime, setFromTime] = useState('10:00');
  const [toTime, setToTime] = useState('12:00');
  const [durationMinutes, setDurationMinutes] = useState<15 | 30 | 45 | 60>(30);
  const [formError, setFormError] = useState('');
  const [formSuccess, setFormSuccess] = useState('');

  const slotsQuery = useQuery({
    queryKey: ['interviewer-slots'],
    queryFn: () => listSlots(token!),
    enabled: Boolean(token),
  });

  const createMutation = useMutation({
    mutationFn: () => {
      const startAt = new Date(`${date}T${fromTime}:00`).toISOString();
      const endAt = new Date(`${date}T${toTime}:00`).toISOString();
      return createSlots({ windows: [{ startAt, endAt }], durationMinutes }, token!);
    },
    onSuccess: (res) => {
      setFormError('');
      setFormSuccess(`Created ${res.created} interview slot(s).`);
      queryClient.invalidateQueries({ queryKey: ['interviewer-slots'] });
    },
    onError: (err) => {
      setFormSuccess('');
      setFormError(formatErrorMessage(err));
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (id: string) => deleteSlot(id, token!),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['interviewer-slots'] }),
    onError: (err) => setFormError(formatErrorMessage(err)),
  });

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    setFormError('');
    setFormSuccess('');
    if (fromTime >= toTime) {
      setFormError('End time must be after start time.');
      return;
    }
    createMutation.mutate();
  };

  const slots = slotsQuery.data ?? [];

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <h1 className="page-title">My Availability</h1>
          <p className="page-subtitle">Create 15, 30, 45, or 60-minute slots for candidates to self-book.</p>
        </div>
      </div>

      <form className="card stack" onSubmit={handleSubmit}>
        <h2>Create Interview Slots</h2>
        {formError && <div className="alert alert--error">{formError}</div>}
        {formSuccess && <div className="alert alert--success">{formSuccess}</div>}

        <div className="form-grid">
          <div className="field">
            <label htmlFor="slot-date">Date</label>
            <input
              id="slot-date"
              type="date"
              className="input"
              value={date}
              onChange={(e) => setDate(e.target.value)}
              required
            />
          </div>

          <div className="field">
            <label htmlFor="slot-duration">Slot Duration</label>
            <select
              id="slot-duration"
              className="select"
              value={durationMinutes}
              onChange={(e) => setDurationMinutes(Number(e.target.value) as 15 | 30 | 45 | 60)}
            >
              <option value={15}>15 minutes</option>
              <option value={30}>30 minutes</option>
              <option value={45}>45 minutes</option>
              <option value={60}>60 minutes</option>
            </select>
          </div>

          <div className="field">
            <label htmlFor="slot-from">From</label>
            <input
              id="slot-from"
              type="time"
              className="input"
              value={fromTime}
              onChange={(e) => setFromTime(e.target.value)}
              required
            />
          </div>

          <div className="field">
            <label htmlFor="slot-to">To</label>
            <input
              id="slot-to"
              type="time"
              className="input"
              value={toTime}
              onChange={(e) => setToTime(e.target.value)}
              required
            />
          </div>
        </div>

        <div className="row">
          <button type="submit" className="btn btn--primary" disabled={createMutation.isPending}>
            {createMutation.isPending ? 'Creating...' : 'Create Slots'}
          </button>
        </div>
      </form>

      <div className="card stack">
        <h2>Your Slots ({slots.length})</h2>
        {slotsQuery.isLoading && <StateBox kind="loading" title="Loading slots..." />}
        {slotsQuery.isError && (
          <StateBox kind="error" title="Could not load slots" description={formatErrorMessage(slotsQuery.error)} />
        )}
        {!slotsQuery.isLoading && !slotsQuery.isError && slots.length === 0 && (
          <StateBox kind="empty" title="No slots created yet" />
        )}

        {slots.length > 0 && (
          <div className="slot-grid">
            {slots.map((slot) => (
              <div key={slot.id} className={`slot-pill ${slot.status === 'BOOKED' ? 'is-booked' : ''}`}>
                <div className="row-between">
                  <strong>{formatDate(slot.startAt)}</strong>
                  <StatusBadge value={slot.status} />
                </div>
                <span>
                  {formatTime(slot.startAt)} - {formatTime(slot.endAt)}
                </span>
                {slot.status === 'OPEN' && (
                  <button
                    type="button"
                    className="btn btn--secondary btn--sm"
                    style={{ marginTop: '0.35rem' }}
                    disabled={deleteMutation.isPending}
                    onClick={() => deleteMutation.mutate(slot.id)}
                  >
                    Remove
                  </button>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </AppShell>
  );
}
