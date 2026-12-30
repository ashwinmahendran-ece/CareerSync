import { useEffect, useState } from 'react';
import { apiFetch, ApiError } from '../lib/api';
import type { Drive } from '../types/api';

export function StudentDrivesPage() {
  const [drives, setDrives] = useState<Drive[]>([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const load = () => {
    setLoading(true);
    apiFetch<Drive[]>('/student/drives/eligible')
      .then(setDrives)
      .catch((e) => setError(e.message || 'Failed to load drives'))
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  const handleApply = async (driveId: number) => {
    setMessage('');
    setError('');
    try {
      await apiFetch(`/student/drives/${driveId}/apply`, { method: 'POST' });
      setMessage('Application submitted successfully!');
      load();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to apply');
    }
  };

  const filtered = drives.filter((d) =>
    `${d.companyName} ${d.jobRole} ${d.location || ''}`.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
        <h2 style={{ margin: 0 }}>Eligible Placement Drives</h2>
        <input
          className="input"
          style={{ maxWidth: 280 }}
          placeholder="Search company, role, location..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <div className="card">Loading eligible drives...</div>
      ) : filtered.length === 0 ? (
        <div className="card">No eligible open drives match your criteria right now.</div>
      ) : (
        <div className="grid-2">
          {filtered.map((d) => (
            <div className="card" key={d.id}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'start' }}>
                <div>
                  <h3 style={{ margin: '0 0 4px' }}>{d.jobRole}</h3>
                  <div style={{ color: 'var(--muted)', fontSize: '0.92rem' }}>
                    {d.companyName} • {d.location || 'TBA'} • {d.jobType}
                  </div>
                </div>
                <span className="badge badge-info">{d.ctcOffered ? `₹${d.ctcOffered} LPA` : 'CTC TBA'}</span>
              </div>
              <div style={{ fontSize: '0.84rem', color: 'var(--muted)', margin: '8px 0 12px' }}>
                Min CGPA: {d.minCgpa ?? 0} · Max Backlogs: {d.maxBacklogs ?? 0} · Deadline: {d.registrationDeadline}
              </div>
              <button className="btn" onClick={() => handleApply(d.id)}>
                Apply Now
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
