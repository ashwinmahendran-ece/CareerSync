import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { apiFetch } from '../lib/api';
import type { Company, Drive } from '../types/api';

export function LandingPage() {
  const { isAuthenticated, isAdmin } = useAuth();
  const [drives, setDrives] = useState<Drive[]>([]);
  const [companies, setCompanies] = useState<Company[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      apiFetch<Drive[]>('/drives/upcoming').catch(() => []),
      apiFetch<Company[]>('/companies').catch(() => []),
    ])
      .then(([d, c]) => {
        setDrives(Array.isArray(d) ? d.slice(0, 6) : []);
        setCompanies(Array.isArray(c) ? c.slice(0, 6) : []);
      })
      .finally(() => setLoading(false));
  }, []);

  const portalPath = isAdmin ? '/admin/dashboard' : '/student/dashboard';

  return (
    <div className="site-wrapper">
      <header className="site-header">
        <div className="site-header-inner">
          <Link to="/" className="brand-mark">PlaceTrack</Link>
          <nav className="header-nav" aria-label="Primary">
            <a href="#drives" className="header-link">Drives</a>
            <a href="#companies" className="header-link">Companies</a>
            {isAuthenticated ? (
              <Link to={portalPath} className="btn btn-sm">Open Portal</Link>
            ) : (
              <>
                <Link to="/login" className="header-link">Sign In</Link>
                <Link to="/register" className="btn btn-sm">Register</Link>
              </>
            )}
          </nav>
        </div>
      </header>

      <main className="site-main">
        <section className="hero-section">
          <h1>Campus placement management for students and placement offices</h1>
          <p className="hero-sub">
            Browse verified recruiting drives, track application rounds, and manage offers with role-based access.
          </p>
          <div className="row-actions" style={{ marginTop: 16 }}>
            {isAuthenticated ? (
              <Link to={portalPath} className="btn">Go to Your Portal</Link>
            ) : (
              <>
                <Link to="/login" className="btn">Sign In</Link>
                <Link to="/register" className="btn btn-secondary">Student Registration</Link>
              </>
            )}
          </div>
        </section>

        <section id="drives" className="page-section">
          <div className="section-head">
            <h2>Upcoming Placement Drives</h2>
            <Link to="/login" className="header-link">Sign in to apply</Link>
          </div>
          {loading ? (
            <div className="card">Loading upcoming drives...</div>
          ) : drives.length === 0 ? (
            <div className="card">No upcoming drives published yet.</div>
          ) : (
            <div className="grid-2">
              {drives.map((d) => (
                <article className="card" key={d.id}>
                  <div className="card-row-top">
                    <div>
                      <strong>{d.jobRole}</strong>
                      <div className="muted-meta">{d.companyName} · {d.location || 'TBA'}</div>
                    </div>
                    <span className="badge badge-info">{d.ctcOffered ? `INR ${d.ctcOffered} LPA` : d.jobType}</span>
                  </div>
                  <div className="muted-meta" style={{ marginTop: 8 }}>
                    Min CGPA: {d.minCgpa ?? 0} · Deadline: {d.registrationDeadline || 'TBA'}
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>

        <section id="companies" className="page-section">
          <div className="section-head">
            <h2>Recruiting Companies</h2>
          </div>
          {loading ? (
            <div className="card">Loading companies...</div>
          ) : companies.length === 0 ? (
            <div className="card">No companies listed yet.</div>
          ) : (
            <div className="grid-3">
              {companies.map((c) => (
                <article className="card" key={c.id}>
                  <strong>{c.name}</strong>
                  <div className="muted-meta" style={{ marginTop: 4 }}>
                    {c.industry || 'Technology'} · {c.headquarters || 'India'}
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>
      </main>

      <footer className="site-footer">
        <div className="site-footer-inner">
          <span>PlaceTrack Campus Placement System</span>
          <div className="row-actions">
            <Link to="/login">Sign In</Link>
            <Link to="/register">Register</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}
