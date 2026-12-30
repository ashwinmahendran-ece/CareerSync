import React, { useEffect, useState } from 'react';
import { apiFetch, ApiError } from '../lib/api';
import type { Application, Company, Drive, PagedResponse } from '../types/api';

export function AdminDrivesPage() {
  const [drives, setDrives] = useState<PagedResponse<Drive> | null>(null);
  const [companies, setCompanies] = useState<Company[]>([]);
  const [selectedDrive, setSelectedDrive] = useState<Drive | null>(null);
  const [apps, setApps] = useState<PagedResponse<Application> | null>(null);
  const [form, setForm] = useState({
    companyId: '',
    jobRole: '',
    jobType: 'FULL_TIME',
    location: 'Bengaluru',
    ctcOffered: 12,
    minCgpa: 7.0,
    maxBacklogs: 0,
    eligibleDepartments: 'CSE,IT,ECE',
    eligibleBatches: '2022-2026',
    registrationDeadline: new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 10),
    driveDate: new Date(Date.now() + 20 * 86400000).toISOString().slice(0, 10),
  });
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const load = () => {
    apiFetch<PagedResponse<Drive>>('/admin/drives?page=0&size=20').then(setDrives);
    apiFetch<PagedResponse<Company>>('/admin/companies?page=0&size=50').then((r) => setCompanies(r.content));
  };

  useEffect(() => { load(); }, []);

  const createDrive = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await apiFetch('/admin/drives', {
        method: 'POST',
        body: JSON.stringify({ ...form, companyId: Number(form.companyId) }),
      });
      setMessage('Placement drive created.');
      load();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to create drive');
    }
  };

  const loadApps = async (drive: Drive) => {
    setSelectedDrive(drive);
    const res = await apiFetch<PagedResponse<Application>>(`/admin/drives/${drive.id}/applications?page=0&size=50`);
    setApps(res);
  };

  const updateAppStatus = async (appId: number, status: string) => {
    await apiFetch(`/admin/applications/${appId}/status`, {
      method: 'PUT',
      body: JSON.stringify({ status, adminRemarks: `Marked as ${status}` }),
    });
    if (selectedDrive) loadApps(selectedDrive);
  };

  const scheduleInterview = async (appId: number) => {
    await apiFetch('/admin/interviews', {
      method: 'POST',
      body: JSON.stringify({
        applicationId: appId,
        roundNumber: 1,
        roundName: 'Technical Round 1',
        roundType: 'TECHNICAL',
        scheduledAt: new Date(Date.now() + 3 * 86400000).toISOString().slice(0, 19),
        durationMinutes: 60,
        locationOrLink: 'https://meet.example.com/round1',
      }),
    });
    setMessage('Interview scheduled.');
    if (selectedDrive) loadApps(selectedDrive);
  };

  const issueOffer = async (app: Application) => {
    await apiFetch('/admin/offers', {
      method: 'POST',
      body: JSON.stringify({
        applicationId: app.id,
        roleTitle: app.jobRole,
        ctc: selectedDrive?.ctcOffered ?? 12.0,
      }),
    });
    setMessage(`Offer issued to ${app.studentName}.`);
    if (selectedDrive) loadApps(selectedDrive);
  };

  return (
    <div>
      <h2 style={{ marginTop: 0 }}>Placement Drives & Applications</h2>
      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      <div className="card">
        <h3 style={{ marginTop: 0 }}>Create Placement Drive</h3>
        <form onSubmit={createDrive} className="grid-2">
          <select className="select" required value={form.companyId} onChange={(e) => setForm({ ...form, companyId: e.target.value })}>
            <option value="">Select Company *</option>
            {companies.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
          <input className="input" placeholder="Job Role *" required value={form.jobRole} onChange={(e) => setForm({ ...form, jobRole: e.target.value })} />
          <input className="input" placeholder="Location" value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} />
          <input className="input" type="number" step="0.1" placeholder="CTC (LPA)" value={form.ctcOffered} onChange={(e) => setForm({ ...form, ctcOffered: Number(e.target.value) })} />
          <input className="input" type="number" step="0.1" placeholder="Min CGPA" value={form.minCgpa} onChange={(e) => setForm({ ...form, minCgpa: Number(e.target.value) })} />
          <input className="input" placeholder="Eligible Depts (comma-sep)" value={form.eligibleDepartments} onChange={(e) => setForm({ ...form, eligibleDepartments: e.target.value })} />
          <input className="input" type="date" value={form.registrationDeadline} onChange={(e) => setForm({ ...form, registrationDeadline: e.target.value })} />
          <input className="input" type="date" value={form.driveDate} onChange={(e) => setForm({ ...form, driveDate: e.target.value })} />
          <div><button className="btn">Create Drive</button></div>
        </form>
      </div>

      <div className="card">
        <h3 style={{ marginTop: 0 }}>All Drives</h3>
        {!drives || drives.content.length === 0 ? (
          <div>No drives created yet.</div>
        ) : (
          <table>
            <thead>
              <tr><th>Company</th><th>Role</th><th>CTC</th><th>Deadline</th><th>Status</th><th>Apps</th><th>Action</th></tr>
            </thead>
            <tbody>
              {drives.content.map((d) => (
                <tr key={d.id}>
                  <td>{d.companyName}</td>
                  <td>{d.jobRole}</td>
                  <td>{d.ctcOffered ? `₹${d.ctcOffered}L` : '-'}</td>
                  <td>{d.registrationDeadline}</td>
                  <td><span className="badge badge-info">{d.status}</span></td>
                  <td>{d.totalApplications}</td>
                  <td>
                    <button className="btn btn-secondary btn-sm" onClick={() => loadApps(d)}>Manage Applications</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      {selectedDrive && apps && (
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Applications for {selectedDrive.companyName} — {selectedDrive.jobRole}</h3>
          {apps.content.length === 0 ? (
            <div>No applications yet.</div>
          ) : (
            <table>
              <thead>
                <tr><th>Student</th><th>Dept</th><th>Status</th><th>Actions</th></tr>
              </thead>
              <tbody>
                {apps.content.map((a) => (
                  <tr key={a.id}>
                    <td>{a.studentName} ({a.rollNumber})</td>
                    <td>{a.department}</td>
                    <td><span className="badge badge-info">{a.status}</span></td>
                    <td>
                      <div className="row-actions">
                        <button className="btn btn-secondary btn-sm" onClick={() => updateAppStatus(a.id, 'SHORTLISTED')}>Shortlist</button>
                        <button className="btn btn-secondary btn-sm" onClick={() => scheduleInterview(a.id)}>Schedule Interview</button>
                        <button className="btn btn-success btn-sm" onClick={() => issueOffer(a)}>Issue Offer</button>
                        <button className="btn btn-danger btn-sm" onClick={() => updateAppStatus(a.id, 'REJECTED')}>Reject</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}
    </div>
  );
}
