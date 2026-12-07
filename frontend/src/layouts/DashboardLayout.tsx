import React, { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Bell,
  Briefcase,
  Building2,
  Calendar,
  FileText,
  LayoutDashboard,
  LogOut,
  Menu,
  PlusCircle,
  Search,
  ShieldCheck,
  Sparkles,
  UserCheck,
  UserCircle,
  Users,
  X,
} from 'lucide-react';
import { useAuth, useToast } from '../hooks';
import { notificationsApi } from '../services/api/notificationsApi';
import type { Role } from '../types';

interface NavItem {
  to: string;
  label: string;
  icon: React.ReactNode;
  badge?: number;
}

export const DashboardLayout: React.FC = () => {
  const { user, logout } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);

  useEffect(() => {
    let active = true;
    const loadUnread = async () => {
      try {
        const count = await notificationsApi.getUnreadCount();
        if (active) setUnreadCount(count);
      } catch {
        // Ignore transient badge errors
      }
    };
    void loadUnread();
    const timer = window.setInterval(loadUnread, 30000);
    return () => {
      active = false;
      window.clearInterval(timer);
    };
  }, []);

  const handleLogout = async () => {
    await logout();
    showToast('Signed out successfully', 'info');
    navigate('/login');
  };

  const navByRole: Record<Role, NavItem[]> = {
    CANDIDATE: [
      { to: '/candidate/dashboard', label: 'Dashboard', icon: <LayoutDashboard className="h-4 w-4" /> },
      { to: '/candidate/jobs', label: 'Browse Jobs', icon: <Search className="h-4 w-4" /> },
      { to: '/candidate/applications', label: 'My Applications', icon: <Briefcase className="h-4 w-4" /> },
      { to: '/candidate/interviews', label: 'Interviews', icon: <Calendar className="h-4 w-4" /> },
      { to: '/candidate/resumes', label: 'Resumes & AI Match', icon: <FileText className="h-4 w-4" /> },
      { to: '/candidate/profile', label: 'Profile', icon: <UserCircle className="h-4 w-4" /> },
      {
        to: '/candidate/notifications',
        label: 'Notifications',
        icon: <Bell className="h-4 w-4" />,
        badge: unreadCount,
      },
    ],
    RECRUITER: [
      { to: '/recruiter/dashboard', label: 'Dashboard', icon: <LayoutDashboard className="h-4 w-4" /> },
      { to: '/recruiter/jobs', label: 'Manage Jobs', icon: <Briefcase className="h-4 w-4" /> },
      { to: '/recruiter/jobs/new', label: 'Create Job (AI)', icon: <PlusCircle className="h-4 w-4" /> },
      { to: '/recruiter/interviews', label: 'Interviews', icon: <Calendar className="h-4 w-4" /> },
      { to: '/recruiter/company', label: 'Company & Team', icon: <Building2 className="h-4 w-4" /> },
      { to: '/recruiter/analytics', label: 'Analytics', icon: <BarChart3 className="h-4 w-4" /> },
      {
        to: '/recruiter/notifications',
        label: 'Notifications',
        icon: <Bell className="h-4 w-4" />,
        badge: unreadCount,
      },
    ],
    ADMIN: [
      { to: '/admin/dashboard', label: 'Overview', icon: <LayoutDashboard className="h-4 w-4" /> },
      { to: '/admin/users', label: 'Users', icon: <Users className="h-4 w-4" /> },
      { to: '/admin/companies', label: 'Companies', icon: <ShieldCheck className="h-4 w-4" /> },
      { to: '/admin/jobs', label: 'Jobs Monitor', icon: <Briefcase className="h-4 w-4" /> },
      { to: '/admin/applications', label: 'Applications', icon: <UserCheck className="h-4 w-4" /> },
      { to: '/admin/analytics', label: 'Analytics', icon: <BarChart3 className="h-4 w-4" /> },
    ],
  };

  const navItems = user ? navByRole[user.role] : [];
  const notificationsPath =
    user?.role === 'RECRUITER'
      ? '/recruiter/notifications'
      : user?.role === 'CANDIDATE'
        ? '/candidate/notifications'
        : '/admin/dashboard';

  return (
    <div className="min-h-screen flex bg-slate-50">
      {sidebarOpen && (
        <div
          className="fixed inset-0 z-40 bg-slate-900/40 lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      <aside
        className={`fixed inset-y-0 left-0 z-50 w-64 bg-white border-r border-slate-200 flex flex-col transition-transform duration-200 lg:static lg:translate-x-0 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex h-16 items-center justify-between px-5 border-b border-slate-200">
          <Link to="/" className="flex items-center gap-2.5 font-semibold text-slate-900">
            <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-600 text-white">
              <Sparkles className="h-4 w-4" />
            </span>
            <span>HireFlow</span>
          </Link>
          <button
            type="button"
            className="lg:hidden text-slate-500"
            onClick={() => setSidebarOpen(false)}
            aria-label="Close sidebar"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              onClick={() => setSidebarOpen(false)}
              className={({ isActive }) =>
                `flex items-center justify-between rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                  isActive
                    ? 'bg-indigo-50 text-indigo-700'
                    : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                }`
              }
            >
              <span className="flex items-center gap-2.5">
                {item.icon}
                {item.label}
              </span>
              {item.badge !== undefined && item.badge > 0 && (
                <span className="rounded-full bg-indigo-600 px-2 py-0.5 text-[11px] font-semibold text-white">
                  {item.badge}
                </span>
              )}
            </NavLink>
          ))}
        </nav>

        <div className="border-t border-slate-200 p-4 space-y-3">
          <div className="flex items-center gap-3">
            <div className="flex h-9 w-9 items-center justify-center rounded-full bg-indigo-100 text-indigo-700 font-semibold text-sm">
              {user?.fullName?.charAt(0).toUpperCase() ?? 'U'}
            </div>
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-medium text-slate-900">{user?.fullName}</p>
              <p className="truncate text-xs text-slate-500">{user?.role}</p>
            </div>
          </div>
          <button type="button" onClick={handleLogout} className="btn-secondary w-full justify-center">
            <LogOut className="h-4 w-4" /> Sign out
          </button>
        </div>
      </aside>

      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b border-slate-200 bg-white px-4 sm:px-6">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden rounded-lg p-2 text-slate-600 hover:bg-slate-100"
              aria-label="Open menu"
            >
              <Menu className="h-5 w-5" />
            </button>
            <span className="text-xs font-medium uppercase tracking-wider text-slate-400">
              {user?.role} WORKSPACE
            </span>
          </div>
          <div className="flex items-center gap-3">
            <Link to="/jobs" className="text-sm font-medium text-slate-600 hover:text-slate-900">
              Public Jobs
            </Link>
            {user?.role !== 'ADMIN' && (
              <Link
                to={notificationsPath}
                className="relative rounded-lg p-2 text-slate-600 hover:bg-slate-100"
                aria-label="Notifications"
              >
                <Bell className="h-5 w-5" />
                {unreadCount > 0 && (
                  <span className="absolute top-1.5 right-1.5 h-2 w-2 rounded-full bg-indigo-600" />
                )}
              </Link>
            )}
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
