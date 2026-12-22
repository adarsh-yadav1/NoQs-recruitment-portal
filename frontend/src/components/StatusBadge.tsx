const TONE_MAP: Record<string, string> = {
  OPEN: 'success',
  SHORTLISTED: 'success',
  SHORTLIST: 'success',
  SELECT: 'success',
  SELECTED: 'success',
  COMPLETED: 'success',
  INTERVIEW_COMPLETED: 'success',
  ACTIVE: 'success',
  INTERNSHIP: 'info',
  FULL_TIME: 'neutral',
  APPLIED: 'info',
  SCHEDULED: 'info',
  INTERVIEW_SCHEDULED: 'info',
  BOOKED: 'info',
  UNDER_REVIEW: 'warning',
  REVIEW: 'warning',
  HOLD: 'warning',
  PENDING: 'warning',
  CLOSED: 'neutral',
  DRAFT: 'neutral',
  DISABLED: 'neutral',
  ARCHIVED: 'neutral',
  WITHDRAWN: 'neutral',
  REJECT: 'danger',
  REJECTED: 'danger',
  CANCELLED: 'danger',
};

export default function StatusBadge({ value, label }: { value: string; label?: string }) {
  const tone = TONE_MAP[value.toUpperCase()] ?? 'neutral';
  const text = label ?? value.replace(/_/g, ' ');
  return <span className={`badge badge--${tone}`}>{text}</span>;
}
