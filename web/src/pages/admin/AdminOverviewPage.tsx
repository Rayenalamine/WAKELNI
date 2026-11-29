import { useEffect, useMemo, useState } from 'react';
import { Alert, Box, Stack } from '@mui/material';
import { useTranslation } from 'react-i18next';
import StoreIcon from '@mui/icons-material/Store';
import CheckCircleIcon from '@mui/icons-material/CheckCircle';
import DeliveryDiningIcon from '@mui/icons-material/DeliveryDining';
import ReceiptLongIcon from '@mui/icons-material/ReceiptLong';
import { AppShell } from '../../components/AppShell';
import { PageHeader } from '../../components/PageHeader';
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
  const { t } = useTranslation();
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
        <PageHeader
          title={t('admin.welcome', { name: profile?.name ?? 'Super Admin' })}
          subtitle={t('admin.overviewSubtitle')}
        />

        {error && <Alert severity="error">{error}</Alert>}

        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(4, 1fr)' },
            gap: 2,
          }}
        >
          <StatCard
            label={t('admin.totalRestaurants')}
            value={restaurants.length}
            icon={<StoreIcon color="primary" />}
          />
          <StatCard
            label={t('admin.activeRestaurants')}
            value={activeRestaurants}
            icon={<CheckCircleIcon color="success" />}
          />
          <StatCard
            label={t('admin.couriers')}
            value={couriers.length}
            icon={<DeliveryDiningIcon color="secondary" />}
          />
          <StatCard
            label={t('admin.ordersToday')}
            value={ordersToday}
            icon={<ReceiptLongIcon color="info" />}
          />
        </Box>
      </Stack>
    </AppShell>
  );
}

