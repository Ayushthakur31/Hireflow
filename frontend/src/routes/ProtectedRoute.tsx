import React from 'react';
import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../hooks';
import { LoadingState } from '../components/ui';
import type { Role } from '../types';

export const ProtectedRoute: React.FC<{ allowedRoles?: Role[] }> = ({ allowedRoles }) => {
  const { user, isLoading, isAuthenticated } = useAuth();

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center p-6">
        <LoadingState message="Verifying session..." />
      </div>
    );
  }

  if (!isAuthenticated || !user) {
    return <Navigate to="/login" replace />;
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    const fallback =
      user.role === 'ADMIN'
        ? '/admin/dashboard'
        : user.role === 'RECRUITER'
          ? '/recruiter/dashboard'
          : '/candidate/dashboard';
    return <Navigate to={fallback} replace />;
  }

  return <Outlet />;
};
