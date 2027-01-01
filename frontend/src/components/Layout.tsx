import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { LogOut, Menu, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export function Layout({ children }: { children: React.ReactNode }) {
  const { user, isAdmin, logout } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const studentLinks = [
    { to: '/student/dashboard', label: 'Overview' },
    { to: '/student/drives', label: 'Drives' },
    { to: '/student/applications', label: 'Applications' },
    { to: '/student/interviews', label: 'Interviews' },
    { to: '/student/offers', label: 'Offers' },
    { to: '/student/profile', label: 'Profile & Docs' },
    { to: '/student/notifications', label: 'Notifications' },
  ];

  const adminLinks = [
    { to: '/admin/dashboard', label: 'Dashboard' },
    { to: '/admin/students', label: 'Students' },
    { to: '/admin/companies', label: 'Companies' },
    { to: '/admin/drives', label: 'Drives & Apps' },
    { to: '/admin/offers-settings', label: 'Offers & Rules' },
  ];

  const links = isAdmin ? adminLinks : studentLinks;

  return (
    <div className="site-wrapper">
      <header className="site-header">
        <div className="site-header-inner">
          <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
            <Link to="/" className="brand-mark">PlaceTrack</Link>
            <span className="badge">{isAdmin ? 'Admin' : 'Student'}</span>
          </div>

          <button
            type="button"
            className="mobile-menu-btn"
            aria-label="Toggle navigation"
            onClick={() => setMenuOpen((o) => !o)}
          >
            {menuOpen ? <X size={18} /> : <Menu size={18} />}
          </button>

          <nav className={`portal-nav ${menuOpen ? 'open' : ''}`} aria-label="Portal navigation">
            {links.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                onClick={() => setMenuOpen(false)}
                className={({ isActive }) => `portal-nav-link ${isActive ? 'active' : ''}`}
              >
                {item.label}
              </NavLink>
            ))}
            <div className="portal-user-bar">
              <span className="muted-meta">{user?.name}</span>
              <button className="btn btn-secondary btn-sm" onClick={handleLogout}>
                <LogOut size={14} />
                <span>Sign out</span>
              </button>
            </div>
          </nav>
        </div>
      </header>

      <main className="site-main">{children}</main>
    </div>
  );
}
