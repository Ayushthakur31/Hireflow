import React from 'react';
import { Link, Outlet } from 'react-router-dom';
import { Briefcase, LogIn, UserPlus } from 'lucide-react';
import { useAuth } from '../hooks';

export const PublicLayout: React.FC = () => {
  const { isAuthenticated, user } = useAuth();

  const dashboardPath =
    user?.role === 'ADMIN'
      ? '/admin/dashboard'
      : user?.role === 'RECRUITER'
        ? '/recruiter/dashboard'
        : '/candidate/dashboard';

  return (
    <div className="min-h-screen flex flex-col bg-slate-50">
      <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-8">
            <Link to="/" className="flex items-center gap-2.5 text-slate-900 font-semibold text-lg">
              <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-600 text-white">
                <Briefcase className="h-4 w-4" />
              </span>
              HireFlow
            </Link>
            <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-slate-600">
              <Link to="/jobs" className="hover:text-slate-900 transition-colors">
                Browse Jobs
              </Link>
              <Link to="/about" className="hover:text-slate-900 transition-colors">
                Platform Architecture
              </Link>
            </nav>
          </div>
          <div className="flex items-center gap-3">
            {isAuthenticated ? (
              <Link to={dashboardPath} className="btn-primary">
                Go to Dashboard
              </Link>
            ) : (
              <>
                <Link to="/login" className="btn-secondary">
                  <LogIn className="h-4 w-4" /> Sign in
                </Link>
                <Link to="/register" className="btn-primary">
                  <UserPlus className="h-4 w-4" /> Get Started
                </Link>
              </>
            )}
          </div>
        </div>
      </header>
      <main className="flex-1">
        <Outlet />
      </main>
      <footer className="border-t border-slate-200 bg-white py-6">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 flex flex-col sm:flex-row items-center justify-between gap-2 text-xs text-slate-500">
          <p>HireFlow Enterprise Recruitment &amp; Applicant Tracking Platform</p>
          <p>Built with Java 21, Spring Boot, PostgreSQL &amp; React TypeScript</p>
        </div>
      </footer>
    </div>
  );
};
