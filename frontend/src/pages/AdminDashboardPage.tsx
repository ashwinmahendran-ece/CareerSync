import { useEffect, useState } from 'react';
import { apiFetch, downloadProtectedFile } from '../lib/api';
import type { AdminDashboard } from '../types/api';

export function AdminDashboardPage() {
  const [stats, setStats] = useState<AdminDashboard | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    apiFetch<AdminDashboard>('/admin/dashboard')
      .then(setStats)
      .catch((e) => setError(e.message || 'Failed to load admin dashboard'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="card">Loading admin dashboard...</div>;
  if (error) return <div className="alert alert-error">{error}</div>;
  if (!stats) return null;

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
        <h2 style={{ margin: 0 }}>Admin Analytics Dashboard</h2>
        <div className="row-actions">
          <button className="btn btn-secondary" onClick={() => downloadProtectedFile('/admin/reports/students/excel', 'students_report.xlsx')}>
            Export Excel
          </button>
          <button className="btn" onClick={() => downloadProtectedFile('/admin/reports/placement/pdf', 'placement_report.pdf')}>
            Export PDF
          </button>
        </div>
      </div>

      <div className="grid-4">
        <div className="card">
          <div className="stat-label">Total Students</div>
          <div className="stat-value">{stats.totalStudents}</div>
        </div>
        <div className="card">
          <div className="stat-label">Placed Students ({stats.placementPercentage}%)</div>
          <div className="stat-value">{stats.placedStudents}</div>
        </div>
        <div className="card">
          <div className="stat-label">Active Drives</div>
          <div className="stat-value">{stats.activeDrives} / {stats.totalDrives}</div>
        </div>
        <div className="card">
          <div className="stat-label">Highest / Avg CTC</div>
          <div className="stat-value">
            {stats.highestCTC ? `₹${stats.highestCTC}L` : '-'} / {stats.averageCTC ? `₹${stats.averageCTC}L` : '-'}
          </div>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Placed by Department</h3>
          {Object.keys(stats.placedByDepartment).length === 0 ? (
            <div style={{ color: 'var(--muted)' }}>No placements recorded yet.</div>
          ) : (
            <table>
              <thead><tr><th>Department</th><th>Placed</th></tr></thead>
              <tbody>
                {Object.entries(stats.placedByDepartment).map(([dept, count]) => (
                  <tr key={dept}><td>{dept}</td><td>{count}</td></tr>
                ))}
              </tbody>
            </table>
          )}
        </div>

        <div className="card">
          <h3 style={{ marginTop: 0 }}>Applications by Status</h3>
          {Object.keys(stats.applicationsByStatus).length === 0 ? (
            <div style={{ color: 'var(--muted)' }}>No applications yet.</div>
          ) : (
            <table>
              <thead><tr><th>Status</th><th>Count</th></tr></thead>
              <tbody>
                {Object.entries(stats.applicationsByStatus).map(([status, count]) => (
                  <tr key={status}><td>{status}</td><td>{count}</td></tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>
    </div>
  );
}
