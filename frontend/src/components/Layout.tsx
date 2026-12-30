import { NavLink, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Briefcase,
  FileText,
  Calendar,
  Award,
  User,
  Building2,
  Users,
  Settings,
  LogOut,
  Bell,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export function Layout({ children }: { children: React.ReactNode }) {
  const { user, isAdmin, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const studentLinks = [
    { to: '/student/dashboard', label: 'Dashboard', icon: <LayoutDashboard size={17} /> },
    { to: '/student/drives', label: 'Eligible Drives', icon: <Briefcase size={17} /> },
    { to: '/student/applications', label: 'Applications', icon: <FileText size={17} /> },
    { to: '/student/interviews', label: 'Interviews', icon: <Calendar size={17} /> },
    { to: '/student/offers', label: 'Offers', icon: <Award size={17} /> },
    { to: '/student/profile', label: 'Profile & Docs', icon: <User size={17} /> },
    { to: '/student/notifications', label: 'Notifications', icon: <Bell size={17} /> },
  ];

  const adminLinks = [
    { to: '/admin/dashboard', label: 'Dashboard', icon: <LayoutDashboard size={17} /> },
    { to: '/admin/students', label: 'Students', icon: <Users size={17} /> },
    { to: '/admin/companies', label: 'Companies', icon: <Building2 size={17} /> },
    { to: '/admin/drives', label: 'Drives & Apps', icon: <Briefcase size={17} /> },
    { to: '/admin/offers-settings', label: 'Offers & Rules', icon: <Settings size={17} /> },
  ];

  const links = isAdmin ? adminLinks : studentLinks;

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="sidebar-brand">PlaceTrack</div>
        {links.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
          >
            {item.icon}
            <span>{item.label}</span>
          </NavLink>
        ))}
        <div style={{ marginTop: 'auto', paddingTop: 16 }}>
          <button className="btn btn-secondary" style={{ width: '100%' }} onClick={handleLogout}>
            <LogOut size={16} />
            <span>Sign out</span>
          </button>
        </div>
      </aside>
      <div className="main-area">
        <header className="topbar">
          <strong>{isAdmin ? 'Placement Admin Portal' : 'Student Placement Portal'}</strong>
          <div style={{ fontSize: '0.9rem', color: 'var(--muted)' }}>
            {user?.name} ({user?.email})
          </div>
        </header>
        <main className="content">{children}</main>
      </div>
    </div>
  );
}
