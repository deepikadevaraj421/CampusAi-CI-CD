import React from 'react';
import { Link } from 'react-router-dom';

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="bg-white border-b border-slate-200 px-6 py-3 flex items-center justify-between">
        <div className="flex items-center gap-3">
          <img
            src="/assets/sece-logo.png"
            alt="Sri Eshwar College of Engineering"
            className="w-10 h-10 rounded-lg object-contain bg-white p-0.5 border border-slate-200"
          />
          <div>
            <div className="font-bold text-slate-900 leading-tight">CampusOne AI</div>
            <div className="text-[11px] text-slate-500">Sri Eshwar College of Engineering</div>
          </div>
        </div>
        <Link
          to="/login"
          className="px-4 py-2 rounded-lg bg-slate-900 text-white text-sm font-medium hover:bg-slate-800"
        >
          Login
        </Link>
      </header>

      <main className="max-w-6xl mx-auto px-6 py-12 grid md:grid-cols-2 gap-10 items-center">
        <div>
          <span className="inline-block px-3 py-1 rounded-full bg-blue-50 text-blue-700 text-xs font-semibold mb-4">
            MongoDB Atlas + Gemini RAG Powered
          </span>
          <h1 className="text-4xl font-extrabold tracking-tight text-slate-900 mb-4">
            Intelligent Campus Management & Academic Analytics
          </h1>
          <p className="text-slate-600 mb-6">
            Unified portal for Admin, HOD, Staff, and Students — featuring attendance, internal &
            semester marks, timetable, study materials, placement profiles, and role-scoped AI Assistants.
          </p>
          <Link
            to="/login"
            className="inline-flex items-center px-5 py-3 rounded-lg bg-blue-600 text-white font-semibold hover:bg-blue-700"
          >
            Sign in to CampusOne AI
          </Link>
        </div>

        <div className="rounded-2xl overflow-hidden shadow-lg border border-slate-200 bg-white">
          <img
            src="/assets/sece-campus.jpg"
            alt="Sri Eshwar College of Engineering Campus"
            className="w-full h-80 object-cover"
          />
        </div>
      </main>
    </div>
  );
}
