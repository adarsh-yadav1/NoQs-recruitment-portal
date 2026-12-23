import { Navigate, useLocation } from 'react-router-dom';
import type { ReactNode } from 'react';
import { roleHomePath, useAuth } from './AuthContext';
import type { Role } from '../types/api';
import StateBox from '../components/StateBox';

interface ProtectedRouteProps {
  allowedRoles?: Role[];
  children: ReactNode;
}

export default function ProtectedRoute({ allowedRoles, children }: ProtectedRouteProps) {
  const { user, isAuthenticated, isLoading } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return (
      <div className="page-center">
        <StateBox kind="loading" title="Restoring session..." />
      </div>
    );
  }

  if (!isAuthenticated || !user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to={roleHomePath(user.role)} replace />;
  }

  return <>{children}</>;
}
