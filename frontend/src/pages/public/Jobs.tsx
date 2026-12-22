import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { listJobs } from '../../api/jobs';
import AppShell from '../../components/AppShell';
import StateBox from '../../components/StateBox';
import StatusBadge from '../../components/StatusBadge';
import { formatDate, formatErrorMessage, formatJobType } from '../../components/format';
import type { JobType } from '../../types/api';

export default function Jobs() {
  const [search, setSearch] = useState('');
  const [department, setDepartment] = useState('');
  const [type, setType] = useState<JobType | ''>('');

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['jobs', { search, department, type }],
    queryFn: () => listJobs({ title: search, department, type, status: 'OPEN', size: 50 }),
  });

  const departments = useMemo(() => {
    const items = data?.items ?? [];
    return Array.from(new Set(items.map((j) => j.department))).sort();
  }, [data?.items]);

  const jobs = data?.items ?? [];

  return (
    <AppShell>
      <div className="page-header">
        <div>
          <h1 className="page-title">Open Roles at NoQs</h1>
          <p className="page-subtitle">Explore internships and full-time openings and apply directly.</p>
        </div>
      </div>

      <div className="filters-bar">
        <input
          type="search"
          className="input"
          placeholder="Search by title, skill, or keyword..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          aria-label="Search jobs"
        />

        <select
          className="select"
          value={department}
          onChange={(e) => setDepartment(e.target.value)}
          aria-label="Filter by department"
        >
          <option value="">All Departments</option>
          {departments.map((dept) => (
            <option key={dept} value={dept}>
              {dept}
            </option>
          ))}
        </select>

        <select
          className="select"
          value={type}
          onChange={(e) => setType(e.target.value as JobType | '')}
          aria-label="Filter by job type"
        >
          <option value="">All Types</option>
          <option value="INTERNSHIP">Internship</option>
          <option value="FULL_TIME">Full-Time</option>
        </select>

        {(search || department || type) && (
          <button
            type="button"
            className="btn btn--secondary"
            onClick={() => {
              setSearch('');
              setDepartment('');
              setType('');
            }}
          >
            Reset
          </button>
        )}
      </div>

      {isLoading && <StateBox kind="loading" title="Loading open positions..." />}

      {isError && (
        <StateBox
          kind="error"
          title="Could not load jobs"
          description={formatErrorMessage(error)}
          actionLabel="Retry"
          onAction={() => refetch()}
        />
      )}

      {!isLoading && !isError && jobs.length === 0 && (
        <StateBox
          kind="empty"
          title="No matching openings found"
          description="Try clearing your search or changing the department and type filters."
        />
      )}

      {!isLoading && !isError && jobs.length > 0 && (
        <div className="jobs-grid">
          {jobs.map((job) => (
            <article key={job.id} className="card job-card">
              <div>
                <div className="job-card__header">
                  <h2 className="job-card__title">{job.title}</h2>
                  <StatusBadge value={job.type} label={formatJobType(job.type)} />
                </div>
                <div className="job-card__meta">
                  <span>{job.department}</span>
                  <span>•</span>
                  <span>{job.openings} {job.openings === 1 ? 'opening' : 'openings'}</span>
                  <span>•</span>
                  <span>{job.experience}</span>
                </div>
              </div>

              <p className="job-card__desc">{job.description}</p>

              <div className="skills-row">
                {job.requiredSkills.slice(0, 4).map((skill) => (
                  <span key={skill} className="skill-chip">
                    {skill}
                  </span>
                ))}
              </div>

              <div className="job-card__footer">
                <span>Closes {formatDate(job.deadline)}</span>
                <Link to={`/jobs/${job.id}`} className="btn btn--primary btn--sm">
                  View Details
                </Link>
              </div>
            </article>
          ))}
        </div>
      )}
    </AppShell>
  );
}
