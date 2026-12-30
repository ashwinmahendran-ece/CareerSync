import { useEffect, useState } from 'react';
import { apiFetch } from '../lib/api';
import type { Offer, PagedResponse, SystemSetting } from '../types/api';

export function AdminOffersAndSettingsPage() {
  const [offers, setOffers] = useState<PagedResponse<Offer> | null>(null);
  const [settings, setSettings] = useState<SystemSetting[]>([]);
  const [message, setMessage] = useState('');

  const load = () => {
    apiFetch<PagedResponse<Offer>>('/admin/offers?page=0&size=20').then(setOffers);
    apiFetch<SystemSetting[]>('/admin/settings').then(setSettings);
  };

  useEffect(() => { load(); }, []);

  const updateSetting = async (key: string, settingValue: string) => {
    await apiFetch(`/admin/settings/${key}`, {
      method: 'PUT',
      body: JSON.stringify({ settingValue }),
    });
    setMessage(`Updated ${key}`);
    load();
  };

  const revokeOffer = async (id: number) => {
    await apiFetch(`/admin/offers/${id}/revoke?remarks=Revoked+by+admin`, { method: 'PUT' });
    setMessage('Offer revoked.');
    load();
  };

  return (
    <div>
      <h2 style={{ marginTop: 0 }}>Offers & Placement Rules</h2>
      {message && <div className="alert alert-success">{message}</div>}

      <div className="card">
        <h3 style={{ marginTop: 0 }}>Placement Policy Settings</h3>
        <table>
          <thead><tr><th>Rule Key</th><th>Description</th><th>Value</th><th>Action</th></tr></thead>
          <tbody>
            {settings.map((s) => (
              <tr key={s.id}>
                <td><code>{s.settingKey}</code></td>
                <td>{s.description}</td>
                <td>
                  <input
                    className="input"
                    style={{ maxWidth: 140 }}
                    defaultValue={s.settingValue}
                    id={`setting-${s.settingKey}`}
                  />
                </td>
                <td>
                  <button
                    className="btn btn-secondary btn-sm"
                    onClick={() => {
                      const el = document.getElementById(`setting-${s.settingKey}`) as HTMLInputElement;
                      updateSetting(s.settingKey, el.value);
                    }}
                  >
                    Save
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="card">
        <h3 style={{ marginTop: 0 }}>Issued Offers</h3>
        {!offers || offers.content.length === 0 ? (
          <div style={{ color: 'var(--muted)' }}>No offers issued yet.</div>
        ) : (
          <table>
            <thead><tr><th>Student</th><th>Company</th><th>Role</th><th>CTC</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>
              {offers.content.map((o) => (
                <tr key={o.id}>
                  <td>{o.studentName} ({o.rollNumber})</td>
                  <td>{o.companyName}</td>
                  <td>{o.roleTitle}</td>
                  <td>₹{o.ctc}L</td>
                  <td><span className="badge badge-info">{o.status}</span></td>
                  <td>
                    {o.status === 'PENDING' && (
                      <button className="btn btn-danger btn-sm" onClick={() => revokeOffer(o.id)}>Revoke</button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
