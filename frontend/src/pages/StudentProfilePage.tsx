import React, { useEffect, useState } from 'react';
import { apiFetch, ApiError, downloadProtectedFile } from '../lib/api';
import type { StudentDocument, StudentProfile } from '../types/api';

export function StudentProfilePage() {
  const [profile, setProfile] = useState<StudentProfile | null>(null);
  const [docs, setDocs] = useState<StudentDocument[]>([]);
  const [docType, setDocType] = useState('RESUME');
  const [docTitle, setDocTitle] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const load = () => {
    Promise.all([
      apiFetch<StudentProfile>('/student/profile'),
      apiFetch<StudentDocument[]>('/student/documents'),
    ])
      .then(([p, d]) => {
        setProfile(p);
        setDocs(d);
      })
      .catch((e) => setError(e.message || 'Failed to load profile'));
  };

  useEffect(() => { load(); }, []);

  const saveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!profile) return;
    setError('');
    setMessage('');
    try {
      const updated = await apiFetch<StudentProfile>('/student/profile', {
        method: 'PUT',
        body: JSON.stringify({
          name: profile.name,
          course: profile.course,
          graduationYear: profile.graduationYear,
          phoneNumber: profile.phoneNumber,
          cgpa: profile.cgpa,
          backlogs: profile.backlogs,
          skills: profile.skills,
          linkedinUrl: profile.linkedinUrl,
          githubUrl: profile.githubUrl,
          portfolioUrl: profile.portfolioUrl,
        }),
      });
      setProfile(updated);
      setMessage('Profile updated successfully.');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to update profile');
    }
  };

  const uploadDoc = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!file) return;
    setError('');
    setMessage('');
    const formData = new FormData();
    formData.append('documentType', docType);
    if (docTitle) formData.append('title', docTitle);
    formData.append('file', file);
    try {
      await apiFetch('/student/documents', { method: 'POST', body: formData });
      setMessage('Document uploaded.');
      setFile(null);
      setDocTitle('');
      load();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Upload failed');
    }
  };

  if (!profile) return <div className="card">Loading profile...</div>;

  return (
    <div>
      <h2 style={{ marginTop: 0 }}>Profile & Documents</h2>
      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      <div className="grid-2">
        <div className="card">
          <h3 style={{ marginTop: 0 }}>Academic & Contact Details</h3>
          <form onSubmit={saveProfile}>
            <div className="form-group">
              <label className="form-label">Full Name</label>
              <input className="input" value={profile.name} onChange={(e) => setProfile({ ...profile, name: e.target.value })} />
            </div>
            <div className="form-group">
              <label className="form-label">Roll Number</label>
              <input className="input" disabled value={profile.rollNumber} />
            </div>
            <div className="form-group">
              <label className="form-label">CGPA</label>
              <input className="input" type="number" step="0.01" value={profile.cgpa ?? ''} onChange={(e) => setProfile({ ...profile, cgpa: Number(e.target.value) })} />
            </div>
            <div className="form-group">
              <label className="form-label">Backlogs</label>
              <input className="input" type="number" value={profile.backlogs ?? 0} onChange={(e) => setProfile({ ...profile, backlogs: Number(e.target.value) })} />
            </div>
            <div className="form-group">
              <label className="form-label">Skills</label>
              <input className="input" value={profile.skills ?? ''} onChange={(e) => setProfile({ ...profile, skills: e.target.value })} />
            </div>
            <div className="form-group">
              <label className="form-label">Phone</label>
              <input className="input" value={profile.phoneNumber ?? ''} onChange={(e) => setProfile({ ...profile, phoneNumber: e.target.value })} />
            </div>
            <button className="btn">Save Profile</button>
          </form>
        </div>

        <div className="card">
          <h3 style={{ marginTop: 0 }}>Upload Document</h3>
          <form onSubmit={uploadDoc}>
            <div className="form-group">
              <label className="form-label">Document Type</label>
              <select className="select" value={docType} onChange={(e) => setDocType(e.target.value)}>
                <option value="RESUME">Resume</option>
                <option value="TRANSCRIPT">Transcript</option>
                <option value="ID_CARD">ID Card</option>
                <option value="CERTIFICATE">Certificate</option>
              </select>
            </div>
            <div className="form-group">
              <label className="form-label">Title</label>
              <input className="input" value={docTitle} onChange={(e) => setDocTitle(e.target.value)} placeholder="e.g. Semester 7 Resume" />
            </div>
            <div className="form-group">
              <label className="form-label">File (PDF, PNG, JPEG max 5MB)</label>
              <input className="input" type="file" accept=".pdf,.png,.jpg,.jpeg" onChange={(e) => setFile(e.target.files?.[0] || null)} required />
            </div>
            <button className="btn">Upload Document</button>
          </form>

          <h4 style={{ marginTop: 22 }}>Uploaded Documents</h4>
          {docs.length === 0 ? (
            <div style={{ color: 'var(--muted)' }}>No documents uploaded yet.</div>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Title</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {docs.map((d) => (
                  <tr key={d.id}>
                    <td>{d.title}</td>
                    <td>{d.documentType}</td>
                    <td><span className="badge badge-info">{d.verificationStatus}</span></td>
                    <td>
                      <button
                        className="btn btn-secondary btn-sm"
                        onClick={() => downloadProtectedFile(`/documents/${d.id}/download`, d.fileName)}
                      >
                        Download
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>
    </div>
  );
}
