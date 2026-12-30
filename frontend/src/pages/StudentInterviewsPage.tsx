import { useEffect, useState } from 'react';
import { apiFetch } from '../lib/api';
import type { InterviewSchedule } from '../types/api';

export function StudentInterviewsPage() {
  const [items, setItems] = useState<InterviewSchedule[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    apiFetch<InterviewSchedule[]>('/student/interviews')
      .then(setItems)
      .catch((e) => setError(e.message || 'Failed to load interviews'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div>
      <h2 style={{ marginTop: 0 }}>Interview Schedule</h2>
      {error && <div className="alert alert-error">{error}</div>}
      <div className="card">
        {loading ? (
          <div>Loading interviews...</div>
        ) : items.length === 0 ? (
          <div>No interviews scheduled yet.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Company</th>
                  <th>Round</th>
                  <th>Type</th>
                  <th>Date & Time</th>
                  <th>Location / Link</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {items.map((i) => (
                  <tr key={i.id}>
                    <td>{i.companyName} ({i.jobRole})</td>
                    <td>#{i.roundNumber} {i.roundName}</td>
                    <td>{i.roundType}</td>
                    <td>{new Date(i.scheduledAt).toLocaleString()}</td>
                    <td>{i.locationOrLink}</td>
                    <td><span className="badge badge-info">{i.status}</span></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
