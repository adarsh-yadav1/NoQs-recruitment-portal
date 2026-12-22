import { useMemo, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { getApplication } from '../../api/applications';
import { bookInterview, listApplicationSlots, rescheduleInterview } from '../../api/interviews';
import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';
import StateBox from '../../components/StateBox';
import { formatDate, formatErrorMessage, formatTime } from '../../components/format';

export default function BookSlot() {
  const { applicationId = '' } = useParams();
  const [searchParams] = useSearchParams();
  const rescheduleId = searchParams.get('reschedule');
  const { token } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [selectedDay, setSelectedDay] = useState<string>('');
  const [selectedSlotId, setSelectedSlotId] = useState<string>('');
  const [bookingError, setBookingError] = useState('');

  const { data: app } = useQuery({
    queryKey: ['application', applicationId],
    queryFn: () => getApplication(applicationId, token!),
    enabled: Boolean(token && applicationId),
  });

  const {
    data: slots = [],
    isLoading,
    isError,
    error,
    refetch,
  } = useQuery({
    queryKey: ['application-slots', applicationId],
    queryFn: () => listApplicationSlots(applicationId, token!),
    enabled: Boolean(token && applicationId),
  });

  const groupedDays = useMemo(() => {
    const groups = new Map<string, typeof slots>();
    for (const slot of slots) {
      const dayKey = new Date(slot.startAt).toLocaleDateString('en-CA');
      const list = groups.get(dayKey) ?? [];
      list.push(slot);
      groups.set(dayKey, list);
    }
    return Array.from(groups.entries());
  }, [slots]);

  const activeDay = selectedDay && groupedDays.some(([d]) => d === selectedDay)
    ? selectedDay
    : (groupedDays[0]?.[0] ?? '');

  const daySlots = useMemo(
    () => groupedDays.find(([d]) => d === activeDay)?.[1] ?? [],
    [groupedDays, activeDay],
  );

  const confirmMutation = useMutation({
    mutationFn: async () => {
      if (!selectedSlotId) throw new Error('Select a time slot first');
      if (rescheduleId) {
        return rescheduleInterview(rescheduleId, selectedSlotId, token!);
      }
      return bookInterview(applicationId, selectedSlotId, token!);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['my-applications'] });
      queryClient.invalidateQueries({ queryKey: ['interviews'] });
      navigate('/candidate/interviews', { replace: true });
    },
    onError: (err) => {
      setBookingError(formatErrorMessage(err, 'That slot could not be booked.'));
      setSelectedSlotId('');
      refetch();
    },
  });

  const timezone = Intl.DateTimeFormat().resolvedOptions().timeZone;

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <Link to="/candidate/interviews">&larr; Back</Link>
          <h1 className="page-title">{rescheduleId ? 'Reschedule Interview' : 'Book Interview Slot'}</h1>
          <p className="page-subtitle">
            {app?.job.title ?? 'Interview'} &middot; Times shown in your timezone ({timezone})
          </p>
        </div>
      </div>

      {bookingError && (
        <div className="alert alert--error" role="alert">
          {bookingError}
        </div>
      )}

      {isLoading && <StateBox kind="loading" title="Loading available slots..." />}

      {isError && (
        <StateBox
          kind="error"
          title="Could not load slots"
          description={formatErrorMessage(error)}
          actionLabel="Retry"
          onAction={() => refetch()}
        />
      )}

      {!isLoading && !isError && slots.length === 0 && (
        <StateBox
          kind="empty"
          title="No open slots right now"
          description="Your assigned interviewer has not opened slots yet. Check back shortly."
        />
      )}

      {!isLoading && !isError && slots.length > 0 && (
        <div className="card stack">
          <div>
            <strong>1. Pick a date</strong>
            <div className="tabs" style={{ marginTop: '0.5rem' }}>
              {groupedDays.map(([dayKey, list]) => (
                <button
                  key={dayKey}
                  type="button"
                  className={`tab-btn ${activeDay === dayKey ? 'is-active' : ''}`}
                  onClick={() => {
                    setSelectedDay(dayKey);
                    setSelectedSlotId('');
                  }}
                >
                  {formatDate(list[0].startAt)} ({list.length})
                </button>
              ))}
            </div>
          </div>

          <div>
            <strong>2. Pick a time</strong>
            <div className="slot-grid" style={{ marginTop: '0.5rem' }}>
              {daySlots.map((slot) => (
                <button
                  key={slot.id}
                  type="button"
                  className={`slot-pill ${selectedSlotId === slot.id ? 'is-selected' : ''}`}
                  onClick={() => setSelectedSlotId(slot.id)}
                >
                  <strong>
                    {formatTime(slot.startAt)} - {formatTime(slot.endAt)}
                  </strong>
                  <span className="muted-note">Available</span>
                </button>
              ))}
            </div>
          </div>

          <div className="row">
            <button
              type="button"
              className="btn btn--primary"
              disabled={!selectedSlotId || confirmMutation.isPending}
              onClick={() => {
                setBookingError('');
                confirmMutation.mutate();
              }}
            >
              {confirmMutation.isPending
                ? 'Confirming...'
                : rescheduleId
                  ? 'Confirm Reschedule'
                  : 'Confirm Booking'}
            </button>
          </div>
        </div>
      )}
    </AppShell>
  );
}
