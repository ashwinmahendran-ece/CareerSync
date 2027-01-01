import { Link } from 'react-router-dom';

export function NotFoundPage() {
  return (
    <div className="auth-page">
      <div className="auth-card" style={{ textAlign: 'center' }}>
        <div className="stat-label" style={{ marginBottom: 6 }}>Error 404</div>
        <h2 style={{ marginTop: 0, marginBottom: 8 }}>Page Not Found</h2>
        <p style={{ color: 'var(--muted)', marginTop: 0, marginBottom: 18 }}>
          The page you requested does not exist or has been moved.
        </p>
        <div className="row-actions" style={{ justifyContent: 'center' }}>
          <Link to="/" className="btn">Back to Home</Link>
          <Link to="/login" className="btn btn-secondary">Sign In</Link>
        </div>
      </div>
    </div>
  );
}
