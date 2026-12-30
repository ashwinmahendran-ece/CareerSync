import { useEffect, useState } from 'react';
import { apiFetch, ApiError } from '../lib/api';
import type { Offer } from '../types/api';

export function StudentOffersPage() {
  const [offers, setOffers] = useState<Offer[]>([]);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const load = () => {
    setLoading(true);
    apiFetch<Offer[]>('/student/offers')
      .then(setOffers)
      .catch((e) => setError(e.message || 'Failed to load offers'))
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  const respond = async (offerId: number, accept: boolean) => {
    setError('');
    setMessage('');
    try {
      await apiFetch(`/student/offers/${offerId}/respond`, {
        method: 'POST',
        body: JSON.stringify({ accept, remarks: accept ? 'Accepted via portal' : 'Declined via portal' }),
      });
      setMessage(accept ? 'Offer accepted! Congratulations!' : 'Offer declined.');
      load();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to respond to offer');
    }
  };

  return (
    <div>
      <h2 style={{ marginTop: 0 }}>My Offers</h2>
      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-error">{error}</div>}
      {loading ? (
        <div className="card">Loading offers...</div>
      ) : offers.length === 0 ? (
        <div className="card">No offers received yet.</div>
      ) : (
        <div className="grid-2">
          {offers.map((o) => (
            <div className="card" key={o.id}>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <h3 style={{ margin: 0 }}>{o.companyName}</h3>
                <span className={`badge ${o.status === 'ACCEPTED' ? 'badge-success' : o.status === 'PENDING' ? 'badge-warning' : 'badge-danger'}`}>
                  {o.status}
                </span>
              </div>
              <p style={{ margin: '6px 0' }}><strong>{o.roleTitle}</strong> — ₹{o.ctc} LPA</p>
              <div style={{ fontSize: '0.86rem', color: 'var(--muted)', marginBottom: 12 }}>
                Location: {o.location || 'TBA'} | Joining: {o.joiningDate || 'TBA'}
              </div>
              {o.status === 'PENDING' && (
                <div className="row-actions">
                  <button className="btn btn-success btn-sm" onClick={() => respond(o.id, true)}>Accept Offer</button>
                  <button className="btn btn-danger btn-sm" onClick={() => respond(o.id, false)}>Decline</button>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
