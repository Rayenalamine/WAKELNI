import { Paper, Typography } from '@mui/material';
import { AppShell } from '../components/AppShell';
import { useAuth } from '../contexts/AuthContext';

/**
 * Placeholder dashboard for RESTAURANT_ADMIN (/restaurant).
 * Menu and live order management will be implemented in Stage 3.
 */
export function RestaurantDashboardPage() {
  const { profile, role } = useAuth();

  return (
    <AppShell title="Restaurant Portal">
      <Paper sx={{ p: 3 }}>
        <Typography variant="h5" gutterBottom>
          Welcome, {profile?.name}
        </Typography>
        <Typography variant="body1" color="text.secondary">
          Signed in with role: <strong>{role}</strong>. Restaurant menu and order tools will be added in Stage 3.
        </Typography>
      </Paper>
    </AppShell>
  );
}

