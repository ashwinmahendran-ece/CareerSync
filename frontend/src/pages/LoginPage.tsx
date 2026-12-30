import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { ApiError } from '../lib/api';

export function LoginPage() {
  const [portal, setPortal] = useState<'STUDENT' | 'ADMIN'>('STUDENT');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const { login, logout } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const user = await login(email, password);
      const isUserAdmin = user.role === 'ROLE_ADMIN' || user.role === 'ROLE_SUPER_ADMIN';
      if (portal === 'ADMIN' && !isUserAdmin) {
        await logout();
        setError('This account is not an Admin account. Please use the Student login tab.');
        return;
      }
      if (portal === 'STUDENT' && isUserAdmin) {
        await logout();
        setError('This is an Admin account. Please switch to the Admin login tab.');
        return;
      }
      navigate(isUserAdmin ? '/admin/dashboard' : '/student/dashboard');
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to sign in.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <h2 style={{ marginTop: 0, marginBottom: 6 }}>PlaceTrack</h2>
        <p style={{ color: 'var(--muted)', marginTop: 0, marginBottom: 18 }}>
          Dual Login Placement Tracker
        </p>

        <div className="tabs" role="tablist">
          <button
            type="button"
            className={`tab-btn ${portal === 'STUDENT' ? 'active' : ''}`}
            onClick={() => setPortal('STUDENT')}
          >
            Student Login
          </button>
          <button
            type="button"
            className={`tab-btn ${portal === 'ADMIN' ? 'active' : ''}`}
            onClick={() => setPortal('ADMIN')}
          >
            Admin Login
          </button>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label" htmlFor="email">Email</label>
            <input
              id="email"
              className="input"
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder={portal === 'ADMIN' ? 'admin@placementtracker.com' : 'student@placementtracker.com'}
            />
          </div>
          <div className="form-group">
            <label className="form-label" htmlFor="password">Password</label>
            <input
              id="password"
              className="input"
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter password"
            />
          </div>
          <button className="btn" style={{ width: '100%', justifyContent: 'center' }} disabled={loading}>
            {loading ? 'Signing in...' : `Sign in as ${portal === 'ADMIN' ? 'Admin' : 'Student'}`}
          </button>
        </form>

        <div style={{ marginTop: 16, display: 'flex', justifyContent: 'space-between', fontSize: '0.88rem' }}>
          <Link to="/forgot-password">Forgot password?</Link>
          {portal === 'STUDENT' && <Link to="/register">Create student account</Link>}
        </div>
      </div>
    </div>
  );
}
