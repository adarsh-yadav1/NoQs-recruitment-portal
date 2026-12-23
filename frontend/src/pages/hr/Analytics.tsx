import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import {
  getAnalyticsOverview,
  getApplicationAnalytics,
  getInterviewAnalytics,
} from '../../api/analytics';
import { useAuth } from '../../auth/AuthContext';
import AppShell from '../../components/AppShell';
import StateBox from '../../components/StateBox';
import { formatErrorMessage } from '../../components/format';
import type { JobType } from '../../types/api';

export default function HrAnalytics() {
  const { token } = useAuth();
  const [groupBy, setGroupBy] = useState<'status' | 'job' | 'day'>('status');
  const [typeFilter, setTypeFilter] = useState<JobType | ''>('');

  const filter = { type: typeFilter };

  const overviewQuery = useQuery({
    queryKey: ['analytics-overview', filter],
    queryFn: () => getAnalyticsOverview(filter, token!),
    enabled: Boolean(token),
  });

  const appsQuery = useQuery({
    queryKey: ['analytics-applications', filter, groupBy],
    queryFn: () => getApplicationAnalytics(filter, groupBy, token!),
    enabled: Boolean(token),
  });

  const interviewsQuery = useQuery({
    queryKey: ['analytics-interviews', filter],
    queryFn: () => getInterviewAnalytics(filter, token!),
    enabled: Boolean(token),
  });

  const buckets = appsQuery.data ?? [];
  const maxBucket = Math.max(1, ...buckets.map((b) => b.count));
  const workload = interviewsQuery.data?.workload ?? [];
  const maxWorkload = Math.max(1, ...workload.map((w) => w.count));

  return (
    <AppShell showSidebar>
      <div className="page-header">
        <div>
          <h1 className="page-title">Recruitment Analytics</h1>
          <p className="page-subtitle">Pipeline volume, conversion rates, and interviewer workload.</p>
        </div>
        <select
          className="select"
          style={{ width: '190px' }}
          value={typeFilter}
          onChange={(e) => setTypeFilter(e.target.value as JobType | '')}
        >
          <option value="">All Job Types</option>
          <option value="INTERNSHIP">Internship</option>
          <option value="FULL_TIME">Full-Time</option>
        </select>
      </div>

      {overviewQuery.isLoading && <StateBox kind="loading" title="Loading analytics..." />}
      {overviewQuery.isError && (
        <StateBox kind="error" title="Could not load analytics" description={formatErrorMessage(overviewQuery.error)} />
      )}

      {overviewQuery.data && (
        <div className="kpi-grid">
          <div className="kpi-card">
            <div className="kpi-card__label">Applications</div>
            <div className="kpi-card__value">{overviewQuery.data.totalApplications}</div>
          </div>
          <div className="kpi-card">
            <div className="kpi-card__label">Shortlisted</div>
            <div className="kpi-card__value">{overviewQuery.data.shortlisted}</div>
          </div>
          <div className="kpi-card">
            <div className="kpi-card__label">Rejected</div>
            <div className="kpi-card__value">{overviewQuery.data.rejected}</div>
          </div>
          <div className="kpi-card">
            <div className="kpi-card__label">Selected</div>
            <div className="kpi-card__value">{overviewQuery.data.selected}</div>
          </div>
          <div className="kpi-card">
            <div className="kpi-card__label">Conversion Rate</div>
            <div className="kpi-card__value">{overviewQuery.data.conversionRate}%</div>
          </div>
        </div>
      )}

      <div className="two-col">
        <div className="card stack">
          <div className="row-between">
            <h2>Applications Breakdown</h2>
            <div className="tabs">
              {(['status', 'job', 'day'] as const).map((tab) => (
                <button
                  key={tab}
                  type="button"
                  className={`tab-btn ${groupBy === tab ? 'is-active' : ''}`}
                  onClick={() => setGroupBy(tab)}
                >
                  By {tab}
                </button>
              ))}
            </div>
          </div>

          {buckets.length === 0 ? (
            <StateBox kind="empty" title="No application data" />
          ) : (
            <div className="stack">
              {buckets.map((bucket) => (
                <div key={bucket.key} className="bar-row">
                  <span>{bucket.key.replace(/_/g, ' ')}</span>
                  <div className="bar-track">
                    <div
                      className="bar-fill"
                      style={{ width: `${Math.round((bucket.count / maxBucket) * 100)}%` }}
                    />
                  </div>
                  <strong>{bucket.count}</strong>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="card stack">
          <h2>Interview Outcomes &amp; Workload</h2>
          {interviewsQuery.data && (
            <>
              <div className="kpi-grid">
                <div className="kpi-card">
                  <div className="kpi-card__label">Pending</div>
                  <div className="kpi-card__value">{interviewsQuery.data.pending}</div>
                </div>
                <div className="kpi-card">
                  <div className="kpi-card__label">Completed</div>
                  <div className="kpi-card__value">{interviewsQuery.data.completed}</div>
                </div>
                <div className="kpi-card">
                  <div className="kpi-card__label">Cancelled</div>
                  <div className="kpi-card__value">{interviewsQuery.data.cancelled}</div>
                </div>
              </div>

              <h3>Interviewer Workload</h3>
              {workload.length === 0 ? (
                <StateBox kind="empty" title="No interview workload yet" />
              ) : (
                <div className="stack">
                  {workload.map((w) => (
                    <div key={w.interviewerId} className="bar-row">
                      <span>{w.name}</span>
                      <div className="bar-track">
                        <div
                          className="bar-fill"
                          style={{ width: `${Math.round((w.count / maxWorkload) * 100)}%` }}
                        />
                      </div>
                      <strong>{w.count}</strong>
                    </div>
                  ))}
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </AppShell>
  );
}
