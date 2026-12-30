import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { ApiError } from '../lib/api';

export function RegisterPage() {
  const [form, setForm] = useState({
    name: '',
    email: '',
    password: '',
    rollNumber: '',
    department: 'CSE',
    course: 'B.Tech',
    graduationYear: 2026,
    batch: '2022-2026',
    semester: 7,
    cgpa: 8.0,
    phoneNumber: '',
  });
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(false);
  const { registerStudent } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setFieldErrors({});
    setLoading(true);
    try {
      await registerStudent(form);
      navigate('/student/dashboard');
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
        setFieldErrors(err.fieldErrors || {});
      } else {
        setError('Registration failed.');
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card" style={{ maxWidth: 540 }}>
        <h2 style={{ marginTop: 0 }}>Student Registration</h2>
        {error && <div className="alert alert-error">{error}</div>}
        <form onSubmit={handleSubmit}>
          <div className="grid-2">
            <div className="form-group">
              <label className="form-label">Full Name</label>
              <input className="input" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
              {fieldErrors.name && <small style={{ color: 'var(--danger)' }}>{fieldErrors.name}</small>}
            </div>
            <div className="form-group">
              <label className="form-label">Email</label>
              <input className="input" type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
              {fieldErrors.email && <small style={{ color: 'var(--danger)' }}>{fieldErrors.email}</small>}
            </div>
            <div className="form-group">
              <label className="form-label">Password (min 8 chars)</label>
              <input className="input" type="password" required minLength={8} value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
              {fieldErrors.password && <small style={{ color: 'var(--danger)' }}>{fieldErrors.password}</small>}
            </div>
            <div className="form-group">
              <label className="form-label">Roll Number</label>
              <input className="input" required value={form.rollNumber} onChange={(e) => setForm({ ...form, rollNumber: e.target.value })} />
            </div>
            <div className="form-group">
              <label className="form-label">Department</label>
              <input className="input" required value={form.department} onChange={(e) => setForm({ ...form, department: e.target.value })} />
            </div>
            <div className="form-group">
              <label className="form-label">Course</label>
              <input className="input" value={form.course} onChange={(e) => setForm({ ...form, course: e.target.value })} />
            </div>
            <div className="form-group">
              <label className="form-label">Batch</label>
              <input className="input" required value={form.batch} onChange={(e) => setForm({ ...form, batch: e.target.value })} />
            </div>
            <div className="form-group">
              <label className="form-label">CGPA</label>
              <input className="input" type="number" step="0.01" min={0} max={10} value={form.cgpa} onChange={(e) => setForm({ ...form, cgpa: Number(e.target.value) })} />
            </div>
          </div>
          <button className="btn" style={{ width: '100%', justifyContent: 'center' }} disabled={loading}>
            {loading ? 'Creating account...' : 'Register'}
          </button>
        </form>
        <p style={{ marginTop: 14, fontSize: '0.88rem' }}>
          Already registered? <Link to="/login">Sign in</Link>
        </p>
      </div>
    </div>
  );
}
