import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiFetch } from '../lib/api';
import type { StudentDashboard } from '../types/api';

export function StudentDashboardPage() {
  const [stats, setStats] = useState<StudentDashboard | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    apiFetch<StudentDashboard>('/student/dashboard')
      .then(setStats)
      .catch((e) => setError(e.message || 'Failed to load dashboard'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="card">Loading dashboard...</div>;
  if (error) return <div className="alert alert-error">{error}</div>;
  if (!stats) return null;

  return (
    <div>
      <h2 style={{ marginTop: 0 }}>Student Dashboard</h2>
      {stats.isPlaced && (
        <div className="alert alert-success">
          Congratulations! You are placed at <strong>{stats.placedCompany}</strong>
          {stats.placedCtc ? ` (CTC: ₹${stats.placedCtc} LPA)` : ''}.
        </div>
      )}

      <div className="grid-4">
        <div className="card">
          <div className="stat-label">Eligible Drives</div>
          <div className="stat-value">{stats.eligibleDrives}</div>
        </div>
        <div className="card">
          <div className="stat-label">Applications Submitted</div>
          <div className="stat-value">{stats.totalApplied}</div>
        </div>
        <div className="card">
          <div className="stat-label">Shortlisted</div>
          <div className="stat-value">{stats.shortlisted}</div>
        </div>
        <div className="card">
          <div className="stat-label">Offers Received</div>
          <div className="stat-value">{stats.offersReceived}</div>
        </div>
      </div>

      <div className="card">
        <h3 style={{ marginTop: 0 }}>Quick Actions</h3>
        <div className="row-actions">
          <Link className="btn" to="/student/drives">Browse Eligible Drives</Link>
          <Link className="btn btn-secondary" to="/student/applications">Track Applications</Link>
          <Link className="btn btn-secondary" to="/student/interviews">View Interview Schedule</Link>
          <Link className="btn btn-secondary" to="/student/profile">Update Profile & Documents</Link>
        </div>
      </div>
    </div>
  );
}
