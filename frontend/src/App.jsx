import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import LandingPage from './pages/LandingPage';
import LoginPage from './pages/LoginPage';
import { RolePortal } from './pages/RolePortal';

function Protected({ roles, children }) {
  const { user, loading } = useAuth();
  if (loading) return <div className="p-8 text-center">Loading...</div>;
  if (!user) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(user.role)) return <Navigate to="/" replace />;
  return children;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<LandingPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route
            path="/admin/*"
            element={
              <Protected roles={['ADMIN']}>
                <RolePortal role="ADMIN" />
              </Protected>
            }
          />
          <Route
            path="/hod/*"
            element={
              <Protected roles={['HOD']}>
                <RolePortal role="HOD" />
              </Protected>
            }
          />
          <Route
            path="/staff/*"
            element={
              <Protected roles={['STAFF', 'HOD']}>
                <RolePortal role="STAFF" />
              </Protected>
            }
          />
          <Route
            path="/student/*"
            element={
              <Protected roles={['STUDENT']}>
                <RolePortal role="STUDENT" />
              </Protected>
            }
          />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
