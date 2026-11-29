import { useEffect, useMemo, useState } from 'react';
import { Alert, Box, Paper, Stack, Typography } from '@mui/material';
import StoreIcon from '@mui/icons-material/Store';
import CheckCircleIcon from '@mui/icons-material/CheckCircle';
import DeliveryDiningIcon from '@mui/icons-material/DeliveryDining';
import ReceiptLongIcon from '@mui/icons-material/ReceiptLong';
import { AppShell } from '../../components/AppShell';
import { StatCard } from '../../components/StatCard';
import { useAuth } from '../../contexts/AuthContext';
import { subscribeToCouriers } from '../../services/adminUserService';
import { subscribeToAllOrders } from '../../services/orderQueryService';
import { subscribeToRestaurants } from '../../services/restaurantService';
import type { Order, Restaurant, UserProfile } from '../../types/models';

/**
 * Super Admin overview page (/admin) showing real-time platform KPIs.
 */
export function AdminOverviewPage() {
  const { profile } = useAuth();
  const [restaurants, setRestaurants] = useState<Restaurant[]>([]);
  const [couriers, setCouriers] = useState<UserProfile[]>([]);
  const [orders, setOrders] = useState<Order[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const unsubRestaurants = subscribeToRestaurants(setRestaurants, (e) => setError(e.message));
    const unsubCouriers = subscribeToCouriers(setCouriers, (e) => setError(e.message));
    const unsubOrders = subscribeToAllOrders(setOrders, (e) => setError(e.message));

    return () => {
      unsubRestaurants();
      unsubCouriers();
      unsubOrders();
    };
  }, []);

  const activeRestaurants = useMemo(
    () => restaurants.filter((r) => r.active).length,
    [restaurants],
  );

  const ordersToday = useMemo(() => {
    const startOfDay = new Date();
    startOfDay.setHours(0, 0, 0, 0);
    return orders.filter((o) => {
      const created = o.createdAt?.toDate?.();
      return created ? created >= startOfDay : false;
    }).length;
  }, [orders]);

  return (
    <AppShell title="Company Admin">
      <Stack spacing={3}>
        <Paper variant="outlined" sx={{ p: 3 }}>
          <Typography variant="h5" gutterBottom>
            Welcome, {profile?.name}
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Manage Djerba restaurants, restaurant admin accounts, delivery fees, couriers, and live orders.
          </Typography>
        </Paper>

        {error && <Alert severity="error">{error}</Alert>}

        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(4, 1fr)' },
            gap: 2,
          }}
        >
          <StatCard
            label="Total Restaurants"
            value={restaurants.length}
            icon={<StoreIcon color="primary" />}
          />
          <StatCard
            label="Active Restaurants"
            value={activeRestaurants}
            icon={<CheckCircleIcon color="success" />}
          />
          <StatCard
            label="Couriers"
            value={couriers.length}
            icon={<DeliveryDiningIcon color="secondary" />}
          />
          <StatCard
            label="Orders Today"
            value={ordersToday}
            icon={<ReceiptLongIcon color="info" />}
          />
        </Box>
      </Stack>
    </AppShell>
  );
}

