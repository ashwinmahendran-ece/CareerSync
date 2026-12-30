import { useEffect, useState } from 'react';
import { apiFetch } from '../lib/api';
import type { NotificationItem, PagedResponse } from '../types/api';

export function StudentNotificationsPage() {
  const [data, setData] = useState<PagedResponse<NotificationItem> | null>(null);
  const [loading, setLoading] = useState(true);

  const load = () => {
    setLoading(true);
    apiFetch<PagedResponse<NotificationItem>>('/student/notifications?page=0&size=30')
      .then(setData)
      .finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  const markAllRead = async () => {
    await apiFetch('/student/notifications/read-all', { method: 'PUT' });
    load();
  };

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
        <h2 style={{ margin: 0 }}>Notifications</h2>
        <button className="btn btn-secondary btn-sm" onClick={markAllRead}>Mark all read</button>
      </div>
      <div className="card">
        {loading ? (
          <div>Loading notifications...</div>
        ) : !data || data.content.length === 0 ? (
          <div>No notifications yet.</div>
        ) : (
          data.content.map((n) => (
            <div key={n.id} style={{ padding: '12px 0', borderBottom: '1px solid var(--border)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <strong>{n.title}</strong>
                <span className={`badge ${n.isRead ? '' : 'badge-info'}`}>{n.isRead ? 'Read' : 'New'}</span>
              </div>
              <div style={{ marginTop: 4, fontSize: '0.92rem' }}>{n.message}</div>
              <div style={{ marginTop: 4, fontSize: '0.78rem', color: 'var(--muted)' }}>
                {new Date(n.createdAt).toLocaleString()}
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
