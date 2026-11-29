import { CssBaseline, ThemeProvider, createTheme } from '@mui/material';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { RequireAuth, RequireRole, getHomePathForRole } from './components/RouteGuards';
import { AuthProvider, useAuth } from './contexts/AuthContext';
import { LoginPage } from './pages/LoginPage';
import { NotFoundPage } from './pages/NotFoundPage';
import { RestaurantDashboardPage } from './pages/RestaurantDashboardPage';
import { UnauthorizedPage } from './pages/UnauthorizedPage';
import { AdminOrdersPage } from './pages/admin/AdminOrdersPage';
import { AdminOverviewPage } from './pages/admin/AdminOverviewPage';
import { CouriersPage } from './pages/admin/CouriersPage';
import { DeliverySettingsPage } from './pages/admin/DeliverySettingsPage';
import { RestaurantsPage } from './pages/admin/RestaurantsPage';

const theme = createTheme({
  palette: {
    primary: {
      main: '#e65100',
    },
    secondary: {
      main: '#00695c',
    },
  },
});

function RootRedirect() {
  const { user, role, loading } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={getHomePathForRole(role)} replace />;
}

/**
 * Root application component: provides MUI theme, AuthContext, and protected routes.
 */
export default function App() {
  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/" element={<RootRedirect />} />
            <Route path="/login" element={<LoginPage />} />

            <Route
              path="/admin"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['SUPER_ADMIN']}>
                    <AdminOverviewPage />
                  </RequireRole>
                </RequireAuth>
              }
            />
            <Route
              path="/admin/restaurants"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['SUPER_ADMIN']}>
                    <RestaurantsPage />
                  </RequireRole>
                </RequireAuth>
              }
            />
            <Route
              path="/admin/settings"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['SUPER_ADMIN']}>
                    <DeliverySettingsPage />
                  </RequireRole>
                </RequireAuth>
              }
            />
            <Route
              path="/admin/couriers"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['SUPER_ADMIN']}>
                    <CouriersPage />
                  </RequireRole>
                </RequireAuth>
              }
            />
            <Route
              path="/admin/orders"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['SUPER_ADMIN']}>
                    <AdminOrdersPage />
                  </RequireRole>
                </RequireAuth>
              }
            />

            <Route
              path="/restaurant/*"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['RESTAURANT_ADMIN']}>
                    <RestaurantDashboardPage />
                  </RequireRole>
                </RequireAuth>
              }
            />

            <Route path="/unauthorized" element={<UnauthorizedPage />} />
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ThemeProvider>
  );
}
