import { useEffect, useState } from 'react';
import { apiFetch, ApiError, downloadProtectedFile } from '../lib/api';
import type { PagedResponse, StudentDocument, StudentProfile } from '../types/api';

export function AdminStudentsPage() {
  const [students, setStudents] = useState<PagedResponse<StudentProfile> | null>(null);
  const [docs, setDocs] = useState<PagedResponse<StudentDocument> | null>(null);
  const [search, setSearch] = useState('');
  const [department, setDepartment] = useState('');
  const [page, setPage] = useState(0);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const load = (p = page) => {
    const params = new URLSearchParams({ page: String(p), size: '10' });
    if (search) params.set('search', search);
    if (department) params.set('department', department);
    apiFetch<PagedResponse<StudentProfile>>(`/admin/students?${params}`)
      .then(setStudents)
      .catch((e) => setError(e.message));
    apiFetch<PagedResponse<StudentDocument>>('/admin/documents?status=PENDING&page=0&size=20')
      .then(setDocs)
      .catch(() => {});
  };

  useEffect(() => { load(page); }, [page, search, department]);

  const toggleEligibility = async (s: StudentProfile) => {
    setError('');
    setMessage('');
    try {
      await apiFetch(`/admin/students/${s.id}/eligibility`, {
        method: 'PUT',
        body: JSON.stringify({
          isPlacementEligible: !s.isPlacementEligible,
          reason: !s.isPlacementEligible ? 'Eligibility restored' : 'Eligibility revoked by admin',
        }),
      });
      setMessage(`Updated eligibility for ${s.name}.`);
      load(page);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Failed to update');
    }
  };

  const verifyDoc = async (docId: number, verificationStatus: 'VERIFIED' | 'REJECTED') => {
    await apiFetch(`/admin/documents/${docId}/verify`, {
      method: 'PUT',
      body: JSON.stringify({ verificationStatus, remarks: `${verificationStatus} by placement office` }),
    });
    setMessage(`Document ${verificationStatus.toLowerCase()}.`);
    load(page);
  };

  return (
    <div>
      <h2 style={{ marginTop: 0 }}>Students & Document Verification</h2>
      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      <div className="card">
        <div style={{ display: 'flex', gap: 10, marginBottom: 14, flexWrap: 'wrap' }}>
          <input
            className="input"
            style={{ maxWidth: 260 }}
            placeholder="Search name, roll, email..."
            value={search}
            onChange={(e) => { setPage(0); setSearch(e.target.value); }}
          />
          <input
            className="input"
            style={{ maxWidth: 160 }}
            placeholder="Department (e.g. CSE)"
            value={department}
            onChange={(e) => { setPage(0); setDepartment(e.target.value); }}
          />
        </div>

        {!students || students.content.length === 0 ? (
          <div>No students found.</div>
        ) : (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Roll No</th>
                    <th>Name</th>
                    <th>Dept / Batch</th>
                    <th>CGPA</th>
                    <th>Eligible</th>
                    <th>Placed</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {students.content.map((s) => (
                    <tr key={s.id}>
                      <td>{s.rollNumber}</td>
                      <td>{s.name}<br /><small style={{ color: 'var(--muted)' }}>{s.email}</small></td>
                      <td>{s.department} ({s.batch})</td>
                      <td>{s.cgpa ?? '-'}</td>
                      <td><span className={`badge ${s.isPlacementEligible ? 'badge-success' : 'badge-danger'}`}>{s.isPlacementEligible ? 'Yes' : 'No'}</span></td>
                      <td>{s.isPlaced ? `${s.placedCompany} (₹${s.placedCtc}L)` : 'No'}</td>
                      <td>
                        <button className="btn btn-secondary btn-sm" onClick={() => toggleEligibility(s)}>
                          {s.isPlacementEligible ? 'Revoke Eligibility' : 'Restore Eligibility'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="pagination">
              <span>Page {students.page + 1} of {Math.max(1, students.totalPages)}</span>
              <div className="row-actions">
                <button className="btn btn-secondary btn-sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>Prev</button>
                <button className="btn btn-secondary btn-sm" disabled={students.last} onClick={() => setPage((p) => p + 1)}>Next</button>
              </div>
            </div>
          </>
        )}
      </div>

      <div className="card">
        <h3 style={{ marginTop: 0 }}>Pending Student Documents</h3>
        {!docs || docs.content.length === 0 ? (
          <div style={{ color: 'var(--muted)' }}>No pending documents.</div>
        ) : (
          <table>
            <thead>
              <tr><th>Student</th><th>Document</th><th>Type</th><th>Actions</th></tr>
            </thead>
            <tbody>
              {docs.content.map((d) => (
                <tr key={d.id}>
                  <td>{d.studentName} ({d.rollNumber})</td>
                  <td>{d.title}</td>
                  <td>{d.documentType}</td>
                  <td>
                    <div className="row-actions">
                      <button className="btn btn-secondary btn-sm" onClick={() => downloadProtectedFile(`/documents/${d.id}/download`, d.fileName)}>View</button>
                      <button className="btn btn-success btn-sm" onClick={() => verifyDoc(d.id, 'VERIFIED')}>Verify</button>
                      <button className="btn btn-danger btn-sm" onClick={() => verifyDoc(d.id, 'REJECTED')}>Reject</button>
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
