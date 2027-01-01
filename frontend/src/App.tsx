import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ProtectedRoute } from './components/ProtectedRoute';
import { Layout } from './components/Layout';
import { LandingPage } from './pages/LandingPage';
import { NotFoundPage } from './pages/NotFoundPage';
import { LoginPage } from './pages/LoginPage';
import { RegisterPage } from './pages/RegisterPage';
import { ForgotPasswordPage } from './pages/ForgotPasswordPage';
import { ResetPasswordPage } from './pages/ResetPasswordPage';
import { StudentDashboardPage } from './pages/StudentDashboardPage';
import { StudentDrivesPage } from './pages/StudentDrivesPage';
import { StudentApplicationsPage } from './pages/StudentApplicationsPage';
import { StudentInterviewsPage } from './pages/StudentInterviewsPage';
import { StudentOffersPage } from './pages/StudentOffersPage';
import { StudentProfilePage } from './pages/StudentProfilePage';
import { StudentNotificationsPage } from './pages/StudentNotificationsPage';
import { AdminDashboardPage } from './pages/AdminDashboardPage';
import { AdminStudentsPage } from './pages/AdminStudentsPage';
import { AdminCompaniesPage } from './pages/AdminCompaniesPage';
import { AdminDrivesPage } from './pages/AdminDrivesPage';
import { AdminOffersAndSettingsPage } from './pages/AdminOffersAndSettingsPage';

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<LandingPage />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      <Route path="/reset-password" element={<ResetPasswordPage />} />

      <Route
        path="/student/*"
        element={
          <ProtectedRoute allowedRoles={['ROLE_STUDENT']}>
            <Layout>
              <Routes>
                <Route path="dashboard" element={<StudentDashboardPage />} />
                <Route path="drives" element={<StudentDrivesPage />} />
                <Route path="applications" element={<StudentApplicationsPage />} />
                <Route path="interviews" element={<StudentInterviewsPage />} />
                <Route path="offers" element={<StudentOffersPage />} />
                <Route path="profile" element={<StudentProfilePage />} />
                <Route path="notifications" element={<StudentNotificationsPage />} />
                <Route path="*" element={<NotFoundPage />} />
              </Routes>
            </Layout>
          </ProtectedRoute>
        }
      />

      <Route
        path="/admin/*"
        element={
          <ProtectedRoute allowedRoles={['ROLE_ADMIN', 'ROLE_SUPER_ADMIN']}>
            <Layout>
              <Routes>
                <Route path="dashboard" element={<AdminDashboardPage />} />
                <Route path="students" element={<AdminStudentsPage />} />
                <Route path="companies" element={<AdminCompaniesPage />} />
                <Route path="drives" element={<AdminDrivesPage />} />
                <Route path="offers-settings" element={<AdminOffersAndSettingsPage />} />
                <Route path="*" element={<NotFoundPage />} />
              </Routes>
            </Layout>
          </ProtectedRoute>
        }
      />

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <AppRoutes />
      </BrowserRouter>
    </AuthProvider>
  );
}
