import React, { useEffect, useState } from 'react';
import { Link, Navigate, Route, Routes } from 'react-router-dom';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import AssistantPanel from '../components/AssistantPanel';

export function RolePortal({ role }) {
  const { user, logout } = useAuth();
  const [overview, setOverview] = useState(null);

  const endpointMap = {
    ADMIN: '/admin/dashboard',
    HOD: '/hod/overview',
    STAFF: '/staff/overview',
    STUDENT: '/student/overview',
  };

  const assistantEndpoint =
    role === 'ADMIN'
      ? '/admin/assistant'
      : role === 'STUDENT'
      ? '/student/assistant'
      : '/staff/assistant';

  useEffect(() => {
    api
      .get(endpointMap[role])
      .then(({ data }) => setOverview(data))
      .catch(() => setOverview(null));
  }, [role]);

  return (
    <div className="min-h-screen flex bg-slate-100">
      <aside className="w-64 bg-slate-900 text-white p-5 flex flex-col justify-between">
        <div>
          <div className="font-bold text-lg mb-1">CampusOne AI</div>
          <div className="text-xs text-slate-400 mb-6">{role} Console</div>
          <nav className="space-y-2 text-sm">
            <Link to="dashboard" className="block px-3 py-2 rounded-lg hover:bg-slate-800">
              Dashboard
            </Link>
            <Link to="assistant" className="block px-3 py-2 rounded-lg hover:bg-slate-800">
              AI Assistant
            </Link>
          </nav>
        </div>
        <div className="text-xs text-slate-400 space-y-2">
          <div>{user?.email}</div>
          <button
            onClick={logout}
            className="w-full py-1.5 rounded bg-slate-800 hover:bg-slate-700 text-white"
          >
            Logout
          </button>
        </div>
      </aside>

      <main className="flex-1 p-6">
        <Routes>
          <Route
            path="dashboard"
            element={
              <div className="bg-white rounded-xl border border-slate-200 p-6">
                <h1 className="text-2xl font-bold mb-4">{role} Dashboard</h1>
                <pre className="text-xs bg-slate-50 p-4 rounded-lg overflow-auto">
                  {overview ? JSON.stringify(overview, null, 2) : 'Loading overview...'}
                </pre>
              </div>
            }
          />
          <Route
            path="assistant"
            element={
              <AssistantPanel
                endpoint={assistantEndpoint}
                title="AI Assistant"
                subtitle="Powered by Gemini + Role-Scoped MongoDB Atlas RAG"
              />
            }
          />
          <Route path="*" element={<Navigate to="dashboard" replace />} />
        </Routes>
      </main>
    </div>
  );
}
