import { Box, CircularProgress } from '@mui/material';
import type { ReactNode } from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import type { UserRole } from '../types/models';

/**
 * Returns the default home route for a given web role.
 */
export function getHomePathForRole(role: UserRole | null): string {
  if (role === 'SUPER_ADMIN') return '/admin';
  if (role === 'RESTAURANT_ADMIN') return '/restaurant';
  return '/login';
}

function FullPageLoader() {
  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
      }}
    >
      <CircularProgress />
    </Box>
  );
}

/**
 * Blocks unauthenticated visitors and redirects them to /login.
 */
export function RequireAuth({ children }: { children: ReactNode }) {
  const { user, profile, loading } = useAuth();

  if (loading) {
    return <FullPageLoader />;
  }

  if (!user || !profile) {
    return <Navigate to="/login" replace />;
  }

  return <>{children}</>;
}

/**
 * Restricts access to users whose role is in allowedRoles.
 * Redirects other signed-in users to /unauthorized (403).
 */
export function RequireRole({
  allowedRoles,
  children,
}: {
  allowedRoles: UserRole[];
  children: ReactNode;
}) {
  const { role, loading } = useAuth();

  if (loading) {
    return <FullPageLoader />;
  }

  if (!role || !allowedRoles.includes(role)) {
    return <Navigate to="/unauthorized" replace />;
  }

  return <>{children}</>;
}

