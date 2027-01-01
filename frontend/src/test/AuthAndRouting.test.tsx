import { describe, it, expect, beforeEach } from 'vitest';
import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { AppRoutes } from '../App';

describe('Dual Login Placement Tracker Frontend', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it('renders the public landing page at root', () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/']}>
          <AppRoutes />
        </MemoryRouter>
      </AuthProvider>
    );

    expect(screen.getByText(/Campus placement management/i)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Student Registration/i })).toBeInTheDocument();
  });

  it('renders custom 404 page for unknown routes', () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/does-not-exist']}>
          <AppRoutes />
        </MemoryRouter>
      </AuthProvider>
    );

    expect(screen.getByText('Page Not Found')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Back to Home/i })).toBeInTheDocument();
  });

  it('redirects unauthenticated users to dual login page', () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/student/dashboard']}>
          <AppRoutes />
        </MemoryRouter>
      </AuthProvider>
    );

    expect(screen.getByText('Dual Login Placement Tracker')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Student Login/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Admin Login/i })).toBeInTheDocument();
  });

  it('switches between Student and Admin login tabs', () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/login']}>
          <AppRoutes />
        </MemoryRouter>
      </AuthProvider>
    );

    const adminTab = screen.getByRole('button', { name: /Admin Login/i });
    fireEvent.click(adminTab);

    expect(screen.getByRole('button', { name: /Sign in as Admin/i })).toBeInTheDocument();
    expect(screen.queryByText(/Create student account/i)).not.toBeInTheDocument();
  });

  it('blocks student role from accessing admin route', () => {
    localStorage.setItem(
      'pt_user',
      JSON.stringify({ id: 1, name: 'Test Student', email: 's@test.com', role: 'ROLE_STUDENT' })
    );
    localStorage.setItem('pt_access_token', 'fake-token');

    render(
      <AuthProvider>
        <MemoryRouter initialEntries={['/admin/dashboard']}>
          <AppRoutes />
        </MemoryRouter>
      </AuthProvider>
    );

    expect(screen.getByText('Student')).toBeInTheDocument();
  });
});
