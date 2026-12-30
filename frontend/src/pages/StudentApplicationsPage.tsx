import { useEffect, useState } from 'react';
import { apiFetch, ApiError } from '../lib/api';
import type { Application, ApplicationStatusHistory, PagedResponse } from '../types/api';

export function StudentApplicationsPage() {
  const [data, setData] = useState<PagedResponse<Application> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [history, setHistory] = useState<ApplicationStatusHistory[] | null>(null);
  const [selectedAppLabel, setSelectedAppLabel] = useState('');

  const load = (p = page) => {
    setLoading(true);
    apiFetch<PagedResponse<Application>>(`/student/applications?page=${p}&size=10`)
      .then(setData)
      .catch((e) => setError(e.message || 'Failed to load applications'))
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(page); }, [page]);

  const withdraw = async (id: number) => {
    setError('');
    setMessage('');
    try {
      await apiFetch(`/student/applications/${id}`, { method: 'DELETE' });
      setMessage('Application withdrawn.');
      load(page);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to withdraw');
    }
  };

  const viewHistory = async (app: Application) => {
    try {
      const items = await apiFetch<ApplicationStatusHistory[]>(`/student/applications/${app.id}/history`);
      setSelectedAppLabel(`${app.companyName} — ${app.jobRole}`);
      setHistory(items);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to load history');
    }
  };

  return (
    <div>
      <h2 style={{ marginTop: 0 }}>My Applications</h2>
      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      <div className="card">
        {loading ? (
          <div>Loading applications...</div>
        ) : !data || data.content.length === 0 ? (
          <div>You have not applied to any drives yet.</div>
        ) : (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Company</th>
                    <th>Role</th>
                    <th>Status</th>
                    <th>Round</th>
                    <th>Applied</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((a) => (
                    <tr key={a.id}>
                      <td>{a.companyName}</td>
                      <td>{a.jobRole}</td>
                      <td><span className="badge badge-info">{a.status}</span></td>
                      <td>{a.currentRound || '-'}</td>
                      <td>{new Date(a.appliedAt).toLocaleDateString()}</td>
                      <td>
                        <div className="row-actions">
                          <button className="btn btn-secondary btn-sm" onClick={() => viewHistory(a)}>
                            Timeline
                          </button>
                          {!['REJECTED', 'WITHDRAWN', 'OFFER_ACCEPTED', 'OFFER_DECLINED'].includes(a.status) && (
                            <button className="btn btn-danger btn-sm" onClick={() => withdraw(a.id)}>
                              Withdraw
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="pagination">
              <span>Page {data.page + 1} of {Math.max(1, data.totalPages)} ({data.totalElements} total)</span>
              <div className="row-actions">
                <button className="btn btn-secondary btn-sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>Prev</button>
                <button className="btn btn-secondary btn-sm" disabled={data.last} onClick={() => setPage((p) => p + 1)}>Next</button>
              </div>
            </div>
          </>
        )}
      </div>

      {history && (
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <h3 style={{ margin: 0 }}>Status Audit Trail: {selectedAppLabel}</h3>
            <button className="btn btn-secondary btn-sm" onClick={() => setHistory(null)}>Close</button>
          </div>
          <ul style={{ marginTop: 12 }}>
            {history.map((h) => (
              <li key={h.id} style={{ marginBottom: 8 }}>
                <strong>{h.toStatus}</strong> {h.fromStatus ? `(from ${h.fromStatus})` : ''} —{' '}
                <span style={{ color: 'var(--muted)' }}>
                  {new Date(h.changedAt).toLocaleString()} by {h.changedByName}
                </span>
                {h.remarks && <div>Remarks: {h.remarks}</div>}
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
