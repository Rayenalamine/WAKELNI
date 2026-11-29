import { useEffect, useMemo, useState } from 'react';
import { Alert, Box, Button, Stack } from '@mui/material';
import CheckCircleIcon from '@mui/icons-material/CheckCircle';
import HourglassTopIcon from '@mui/icons-material/HourglassTop';
import NotificationsActiveIcon from '@mui/icons-material/NotificationsActive';
import TakeoutDiningIcon from '@mui/icons-material/TakeoutDining';
import { Link as RouterLink } from 'react-router-dom';
import { AppShell } from '../../components/AppShell';
import { PageHeader } from '../../components/PageHeader';
import { StatCard } from '../../components/StatCard';
import { useAuth } from '../../contexts/AuthContext';
import { subscribeToRestaurantOrders } from '../../services/orderService';
import { subscribeToRestaurant } from '../../services/restaurantService';
import type { Order, Restaurant } from '../../types/models';

/**
 * Restaurant Admin dashboard (/restaurant) showing live order KPIs.
 */
export function RestaurantOverviewPage() {
  const { profile } = useAuth();
  const restaurantId = profile?.restaurantId;

  const [restaurant, setRestaurant] = useState<Restaurant | null>(null);
  const [orders, setOrders] = useState<Order[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!restaurantId) return;
    const unsubRest = subscribeToRestaurant(restaurantId, setRestaurant, (e) => setError(e.message));
    const unsubOrders = subscribeToRestaurantOrders(restaurantId, setOrders, (e) => setError(e.message));
    return () => {
      unsubRest();
      unsubOrders();
    };
  }, [restaurantId]);

  const counts = useMemo(() => {
    const startOfDay = new Date();
    startOfDay.setHours(0, 0, 0, 0);

    let placed = 0;
    let inProgress = 0;
    let ready = 0;
    let deliveredToday = 0;

    for (const o of orders) {
      if (o.status === 'PLACED') placed += 1;
      else if (o.status === 'ACCEPTED' || o.status === 'PREPARING') inProgress += 1;
      else if (o.status === 'READY') ready += 1;
      else if (o.status === 'DELIVERED') {
        const dt = o.updatedAt?.toDate?.() ?? o.createdAt?.toDate?.();
        if (dt && dt >= startOfDay) deliveredToday += 1;
      }
    }

    return { placed, inProgress, ready, deliveredToday };
  }, [orders]);

  return (
    <AppShell title={restaurant?.name ?? 'Restaurant Portal'}>
      <Stack spacing={3}>
        <PageHeader
          title={`Welcome, ${profile?.name ?? 'Restaurant Admin'}`}
          subtitle={
            restaurant
              ? `${restaurant.name} • ${restaurant.address}`
              : 'Manage your menu, live orders, and opening hours.'
          }
          action={
            <Button component={RouterLink} to="/restaurant/orders" variant="contained">
              Open Orders Board
            </Button>
          }
        />

        {!restaurantId && (
          <Alert severity="error">
            Your account is missing a linked restaurantId. Contact the Super Admin.
          </Alert>
        )}
        {error && <Alert severity="error">{error}</Alert>}

        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(4, 1fr)' },
            gap: 2,
          }}
        >
          <StatCard
            label="New Orders"
            value={counts.placed}
            icon={<NotificationsActiveIcon color="warning" />}
          />
          <StatCard
            label="In Progress"
            value={counts.inProgress}
            icon={<HourglassTopIcon color="primary" />}
          />
          <StatCard
            label="Ready for Pickup"
            value={counts.ready}
            icon={<TakeoutDiningIcon color="secondary" />}
          />
          <StatCard
            label="Delivered Today"
            value={counts.deliveredToday}
            icon={<CheckCircleIcon color="success" />}
          />
        </Box>
      </Stack>
    </AppShell>
  );
}

