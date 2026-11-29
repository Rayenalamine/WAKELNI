import { Card, CardContent, Stack, Typography } from '@mui/material';
import { AppShell } from '../components/AppShell';
import { PageHeader } from '../components/PageHeader';
import { useAuth } from '../contexts/AuthContext';

/**
 * Placeholder dashboard for RESTAURANT_ADMIN (/restaurant).
 * Menu and live order management will be implemented in Stage 3.
 */
export function RestaurantDashboardPage() {
  const { profile, role } = useAuth();

  return (
    <AppShell title="Restaurant Portal">
      <Stack spacing={3}>
        <PageHeader
          title={`Welcome, ${profile?.name ?? 'Restaurant Admin'}`}
          subtitle="Manage your menu items, live incoming orders, and restaurant hours."
        />
        <Card>
          <CardContent>
            <Typography variant="body1" sx={{ color: 'text.secondary' }}>
              Signed in with role: <strong>{role}</strong>. Restaurant menu and live order tools will be added in Stage 3.
            </Typography>
          </CardContent>
        </Card>
      </Stack>
    </AppShell>
  );
}
