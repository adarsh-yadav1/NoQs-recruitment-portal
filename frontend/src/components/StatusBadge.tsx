const TONE_MAP: Record<string, string> = {
  OPEN: 'success',
  SHORTLISTED: 'success',
  SELECTED: 'success',
  COMPLETED: 'success',
  ACTIVE: 'success',
  INTERNSHIP: 'info',
  FULL_TIME: 'neutral',
  APPLIED: 'info',
  UNDER_REVIEW: 'warning',
  INTERVIEW_SCHEDULED: 'info',
  CLOSED: 'neutral',
  DRAFT: 'neutral',
  REJECTED: 'danger',
  CANCELLED: 'danger',
  WITHDRAWN: 'neutral',
};

export default function StatusBadge({ value, label }: { value: string; label?: string }) {
  const tone = TONE_MAP[value.toUpperCase()] ?? 'neutral';
  const text = label ?? value.replace(/_/g, ' ');
  return <span className={`badge badge--${tone}`}>{text}</span>;
}
