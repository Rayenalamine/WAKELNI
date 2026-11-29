import { Paper, Typography } from '@mui/material';
import { AppShell } from '../components/AppShell';
import { useAuth } from '../contexts/AuthContext';

/**
 * Placeholder dashboard for SUPER_ADMIN (/admin).
 * Full company management features will be implemented in Stage 2.
 */
export function AdminDashboardPage() {
  const { profile, role } = useAuth();

  return (
    <AppShell title="Company Admin">
      <Paper sx={{ p: 3 }}>
        <Typography variant="h5" gutterBottom>
          Welcome, {profile?.name}
        </Typography>
        <Typography variant="body1" color="text.secondary">
          Signed in with role: <strong>{role}</strong>. Company management tools will be added in Stage 2.
        </Typography>
      </Paper>
    </AppShell>
  );
}
