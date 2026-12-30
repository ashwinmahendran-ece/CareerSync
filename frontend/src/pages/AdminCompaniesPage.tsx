import React, { useEffect, useState } from 'react';
import { apiFetch, ApiError } from '../lib/api';
import type { Company, PagedResponse } from '../types/api';

export function AdminCompaniesPage() {
  const [companies, setCompanies] = useState<PagedResponse<Company> | null>(null);
  const [search, setSearch] = useState('');
  const [form, setForm] = useState({
    name: '',
    industry: '',
    headquarters: '',
    contactPerson: '',
    contactEmail: '',
    contactPhone: '',
  });
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const load = () => {
    const params = new URLSearchParams({ page: '0', size: '50' });
    if (search) params.set('search', search);
    apiFetch<PagedResponse<Company>>(`/admin/companies?${params}`)
      .then(setCompanies)
      .catch((e) => setError(e.message));
  };

  useEffect(() => { load(); }, [search]);

  const createCompany = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await apiFetch('/admin/companies', { method: 'POST', body: JSON.stringify(form) });
      setMessage('Company added.');
      setForm({ name: '', industry: '', headquarters: '', contactPerson: '', contactEmail: '', contactPhone: '' });
      load();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to create company');
    }
  };

  const verify = async (id: number, verificationStatus: 'VERIFIED' | 'REJECTED') => {
    await apiFetch(`/admin/companies/${id}/verify`, {
      method: 'PUT',
      body: JSON.stringify({ verificationStatus, remarks: `${verificationStatus} by admin` }),
    });
    setMessage(`Company ${verificationStatus.toLowerCase()}.`);
    load();
  };

  return (
    <div>
      <h2 style={{ marginTop: 0 }}>Companies & Recruiters</h2>
      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      <div className="card">
        <h3 style={{ marginTop: 0 }}>Add Company</h3>
        <form onSubmit={createCompany} className="grid-2">
          <input className="input" placeholder="Company Name *" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          <input className="input" placeholder="Industry" value={form.industry} onChange={(e) => setForm({ ...form, industry: e.target.value })} />
          <input className="input" placeholder="Headquarters" value={form.headquarters} onChange={(e) => setForm({ ...form, headquarters: e.target.value })} />
          <input className="input" placeholder="Recruiter Contact Name" value={form.contactPerson} onChange={(e) => setForm({ ...form, contactPerson: e.target.value })} />
          <input className="input" placeholder="Recruiter Email" type="email" value={form.contactEmail} onChange={(e) => setForm({ ...form, contactEmail: e.target.value })} />
          <input className="input" placeholder="Recruiter Phone" value={form.contactPhone} onChange={(e) => setForm({ ...form, contactPhone: e.target.value })} />
          <div><button className="btn">Add Company</button></div>
        </form>
      </div>

      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 12 }}>
          <h3 style={{ margin: 0 }}>Registered Companies</h3>
          <input className="input" style={{ maxWidth: 240 }} placeholder="Search companies..." value={search} onChange={(e) => setSearch(e.target.value)} />
        </div>
        {!companies || companies.content.length === 0 ? (
          <div>No companies found.</div>
        ) : (
          <table>
            <thead>
              <tr><th>Company</th><th>Industry</th><th>Recruiter</th><th>Verification</th><th>Actions</th></tr>
            </thead>
            <tbody>
              {companies.content.map((c) => (
                <tr key={c.id}>
                  <td><strong>{c.name}</strong><br /><small style={{ color: 'var(--muted)' }}>{c.headquarters}</small></td>
                  <td>{c.industry || '-'}</td>
                  <td>{c.contactPerson || '-'}<br /><small>{c.contactEmail}</small></td>
                  <td><span className={`badge ${c.verificationStatus === 'VERIFIED' ? 'badge-success' : c.verificationStatus === 'REJECTED' ? 'badge-danger' : 'badge-warning'}`}>{c.verificationStatus}</span></td>
                  <td>
                    <div className="row-actions">
                      {c.verificationStatus !== 'VERIFIED' && (
                        <button className="btn btn-success btn-sm" onClick={() => verify(c.id, 'VERIFIED')}>Verify</button>
                      )}
                      {c.verificationStatus !== 'REJECTED' && (
                        <button className="btn btn-danger btn-sm" onClick={() => verify(c.id, 'REJECTED')}>Reject</button>
                      )}
                    </div>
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
