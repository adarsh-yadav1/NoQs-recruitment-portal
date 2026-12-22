import { Link, useNavigate, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { getJob } from '../../api/jobs';
import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';
import StateBox from '../../components/StateBox';
import StatusBadge from '../../components/StatusBadge';
import { formatDate, formatErrorMessage, formatJobType } from '../../components/format';

export default function JobDetail() {
  const { jobId = '' } = useParams();
  const { user, isAuthenticated } = useAuth();
  const navigate = useNavigate();

  const { data: job, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['job', jobId],
    queryFn: () => getJob(jobId),
    enabled: Boolean(jobId),
  });

  const handleApply = () => {
    if (!isAuthenticated || !user) {
      navigate('/login', { state: { from: `/jobs/${jobId}` } });
      return;
    }
    navigate(`/candidate/apply/${jobId}`);
  };

  return (
    <AppShell>
      <div className="page-header">
        <div>
          <Link to="/jobs">&larr; Back to all jobs</Link>
        </div>
      </div>

      {isLoading && <StateBox kind="loading" title="Loading job details..." />}

      {isError && (
        <StateBox
          kind="error"
          title="Unable to load job"
          description={formatErrorMessage(error)}
          actionLabel="Retry"
          onAction={() => refetch()}
        />
      )}

      {!isLoading && !isError && job && (
        <div className="detail-grid">
          <section className="card detail-section">
            <div className="job-card__header">
              <div>
                <h1 className="page-title">{job.title}</h1>
                <p className="page-subtitle">
                  {job.department} &middot; {formatJobType(job.type)}
                </p>
              </div>
              <StatusBadge value={job.status} />
            </div>

            <h3>Role Description</h3>
            <p>{job.description}</p>

            <h3>Required Skills</h3>
            <div className="skills-row">
              {job.requiredSkills.map((skill) => (
                <span key={skill} className="skill-chip">
                  {skill}
                </span>
              ))}
            </div>
          </section>

          <aside className="card detail-section">
            <h3>Role Summary</h3>
            <div className="meta-list">
              <div className="meta-item">
                <span className="meta-item__label">Type</span>
                <span className="meta-item__value">{formatJobType(job.type)}</span>
              </div>
              <div className="meta-item">
                <span className="meta-item__label">Experience</span>
                <span className="meta-item__value">{job.experience}</span>
              </div>
              <div className="meta-item">
                <span className="meta-item__label">Education</span>
                <span className="meta-item__value">{job.education}</span>
              </div>
              <div className="meta-item">
                <span className="meta-item__label">Openings</span>
                <span className="meta-item__value">{job.openings}</span>
              </div>
              <div className="meta-item">
                <span className="meta-item__label">Deadline</span>
                <span className="meta-item__value">{formatDate(job.deadline)}</span>
              </div>
            </div>

            {job.status !== 'OPEN' ? (
              <button type="button" className="btn btn--secondary" disabled>
                Applications Closed
              </button>
            ) : !isAuthenticated ? (
              <button type="button" className="btn btn--primary" onClick={handleApply}>
                Sign in to Apply
              </button>
            ) : user?.role === 'CAN' ? (
              <button type="button" className="btn btn--primary" onClick={handleApply}>
                Apply for this Role
              </button>
            ) : (
              <p className="page-subtitle">Signed in as {user?.role}. Switch to a candidate account to apply.</p>
            )}
          </aside>
        </div>
      )}
    </AppShell>
  );
}
