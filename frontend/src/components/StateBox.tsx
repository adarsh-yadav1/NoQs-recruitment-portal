interface StateBoxProps {
  kind: 'loading' | 'empty' | 'error';
  title: string;
  description?: string;
  actionLabel?: string;
  onAction?: () => void;
}

export default function StateBox({
  kind,
  title,
  description,
  actionLabel,
  onAction,
}: StateBoxProps) {
  return (
    <div className={`state-box state-box--${kind}`} role={kind === 'error' ? 'alert' : 'status'}>
      <p className="state-box__title">{title}</p>
      {description && <p className="state-box__desc">{description}</p>}
      {actionLabel && onAction && (
        <button type="button" className="btn btn--secondary btn--sm" onClick={onAction}>
          {actionLabel}
        </button>
      )}
    </div>
  );
}
