import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { RequireAuth, RequireRole, getHomePathForRole } from './components/RouteGuards';
import { AuthProvider, useAuth } from './contexts/AuthContext';
import { ThemeModeProvider } from './contexts/ThemeModeContext';
import { LoginPage } from './pages/LoginPage';
import { NotFoundPage } from './pages/NotFoundPage';
import { UnauthorizedPage } from './pages/UnauthorizedPage';
import { AdminOrdersPage } from './pages/admin/AdminOrdersPage';
import { AdminOverviewPage } from './pages/admin/AdminOverviewPage';
import { AdminApplicationsPage } from './pages/admin/AdminApplicationsPage';
import { AdminLedgerPage } from './pages/admin/AdminLedgerPage';
import { PartnerApplyPage } from './pages/PartnerApplyPage';
import { CustomerExplorePage } from './pages/CustomerExplorePage';
import { CouriersPage } from './pages/admin/CouriersPage';
import { DeliverySettingsPage } from './pages/admin/DeliverySettingsPage';
import { RestaurantsPage } from './pages/admin/RestaurantsPage';
import { StyleguidePage } from './pages/dev/StyleguidePage';
import { RestaurantMenuPage } from './pages/restaurant/RestaurantMenuPage';
import { RestaurantOrdersPage } from './pages/restaurant/RestaurantOrdersPage';
import { RestaurantOverviewPage } from './pages/restaurant/RestaurantOverviewPage';
import { RestaurantProfilePage } from './pages/restaurant/RestaurantProfilePage';
import { RestaurantFinancesPage } from './pages/restaurant/RestaurantFinancesPage';

function RootRedirect() {
  const { user, role, loading } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={getHomePathForRole(role)} replace />;
}

/**
 * Root application component: provides ThemeModeProvider (from design/tokens.json),
 * AuthContext, and protected routes.
 */
export default function App() {
  return (
    <ThemeModeProvider>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/" element={<RootRedirect />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/explore" element={<CustomerExplorePage />} />
            <Route path="/apply" element={<PartnerApplyPage />} />

            {import.meta.env.DEV && (
              <Route path="/dev/styleguide" element={<StyleguidePage />} />
            )}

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
              path="/admin/applications"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['SUPER_ADMIN']}>
                    <AdminApplicationsPage />
                  </RequireRole>
                </RequireAuth>
              }
            />
            <Route
              path="/admin/ledger"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['SUPER_ADMIN']}>
                    <AdminLedgerPage />
                  </RequireRole>
                </RequireAuth>
              }
            />

            <Route
              path="/restaurant"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['RESTAURANT_ADMIN']}>
                    <RestaurantOverviewPage />
                  </RequireRole>
                </RequireAuth>
              }
            />
            <Route
              path="/restaurant/menu"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['RESTAURANT_ADMIN']}>
                    <RestaurantMenuPage />
                  </RequireRole>
                </RequireAuth>
              }
            />
            <Route
              path="/restaurant/orders"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['RESTAURANT_ADMIN']}>
                    <RestaurantOrdersPage />
                  </RequireRole>
                </RequireAuth>
              }
            />
            <Route
              path="/restaurant/profile"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['RESTAURANT_ADMIN']}>
                    <RestaurantProfilePage />
                  </RequireRole>
                </RequireAuth>
              }
            />
            <Route
              path="/restaurant/finances"
              element={
                <RequireAuth>
                  <RequireRole allowedRoles={['RESTAURANT_ADMIN']}>
                    <RestaurantFinancesPage />
                  </RequireRole>
                </RequireAuth>
              }
            />

            {/* Convenience redirect so /admin/login works like /login */}
            <Route path="/admin/login" element={<Navigate to="/login" replace />} />
            <Route path="/unauthorized" element={<UnauthorizedPage />} />
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ThemeModeProvider>
  );
}
