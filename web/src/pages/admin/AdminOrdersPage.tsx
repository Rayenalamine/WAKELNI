import { useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  Alert,
  FormControl,
  InputLabel,
  MenuItem,
  Paper,
  Select,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
} from '@mui/material';
import { AppShell } from '../../components/AppShell';
import { EmptyState } from '../../components/EmptyState';
import { PageHeader } from '../../components/PageHeader';
import { PriceText } from '../../components/PriceText';
import { StatusChip } from '../../components/StatusChip';
import { TableSkeleton } from '../../components/TableSkeleton';
import { subscribeToAllOrders } from '../../services/orderQueryService';
import { subscribeToRestaurants } from '../../services/restaurantService';
import type { Order, OrderStatus, Restaurant } from '../../types/models';

const ALL_STATUSES: OrderStatus[] = [
  'PLACED',
  'ACCEPTED',
  'REJECTED',
  'CANCELLED',
  'PREPARING',
  'READY',
  'PICKED_UP',
  'DELIVERED',
];

/**
 * FR-14: Read-only real-time order list for Super Admin with client-side filters.
 */
export function AdminOrdersPage() {
  const { t } = useTranslation();
  const [orders, setOrders] = useState<Order[]>([]);
  const [restaurants, setRestaurants] = useState<Restaurant[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [statusFilter, setStatusFilter] = useState<OrderStatus | 'ALL'>('ALL');
  const [restaurantFilter, setRestaurantFilter] = useState<string>('ALL');

  useEffect(() => {
    const unsubOrders = subscribeToAllOrders(
      (list) => {
        setOrders(list);
        setLoading(false);
      },
      (err) => {
        setError(err.message);
        setLoading(false);
      },
    );
    const unsubRestaurants = subscribeToRestaurants(setRestaurants, (err) => setError(err.message));

    return () => {
      unsubOrders();
      unsubRestaurants();
    };
  }, []);

  const restaurantNames = useMemo(() => {
    const map = new Map<string, string>();
    for (const r of restaurants) {
      if (r.id) map.set(r.id, r.name);
    }
    return map;
  }, [restaurants]);

  const filtered = useMemo(() => {
    return orders.filter((o) => {
      if (statusFilter !== 'ALL' && o.status !== statusFilter) return false;
      if (restaurantFilter !== 'ALL' && o.restaurantId !== restaurantFilter) return false;
      return true;
    });
  }, [orders, statusFilter, restaurantFilter]);

  return (
    <AppShell title="Orders">
      <Stack spacing={3}>
        <PageHeader
          title={t('admin.ordersTitle')}
          subtitle={t('admin.ordersSubtitle')}
        />

        {error && <Alert severity="error">{error}</Alert>}

        <Paper variant="outlined" sx={{ p: 2 }}>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
            <FormControl size="small" sx={{ minWidth: 200 }}>
              <InputLabel>{t('common.status')}</InputLabel>
              <Select
                label={t('common.status')}
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value as OrderStatus | 'ALL')}
              >
                <MenuItem value="ALL">{t('admin.allStatuses')}</MenuItem>
                {ALL_STATUSES.map((s) => (
                  <MenuItem key={s} value={s}>
                    {s}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>

            <FormControl size="small" sx={{ minWidth: 220 }}>
              <InputLabel>{t('admin.restaurant')}</InputLabel>
              <Select
                label={t('admin.restaurant')}
                value={restaurantFilter}
                onChange={(e) => setRestaurantFilter(e.target.value)}
              >
                <MenuItem value="ALL">{t('admin.allRestaurants')}</MenuItem>
                {restaurants.map((r) => (
                  <MenuItem key={r.id} value={r.id ?? ''}>
                    {r.name}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
          </Stack>
        </Paper>

        {loading ? (
          <Paper variant="outlined">
            <TableSkeleton columns={5} />
          </Paper>
        ) : filtered.length === 0 ? (
          <EmptyState
            title={t('admin.noOrders')}
            description={t('admin.noOrdersDesc')}
          />
        ) : (
          <TableContainer component={Paper} variant="outlined">
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>{t('admin.orderId')}</TableCell>
                  <TableCell>{t('admin.restaurant')}</TableCell>
                  <TableCell>{t('common.status')}</TableCell>
                  <TableCell>{t('admin.total')}</TableCell>
                  <TableCell>{t('admin.createdAt')}</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {filtered.map((o) => (
                  <TableRow key={o.id}>
                    <TableCell>{o.id?.slice(0, 8)}...</TableCell>
                    <TableCell>{restaurantNames.get(o.restaurantId) ?? o.restaurantId}</TableCell>
                    <TableCell>
                      <StatusChip status={o.status} />
                    </TableCell>
                    <TableCell>
                      <PriceText amount={o.total ?? 0} />
                    </TableCell>
                    <TableCell>{o.createdAt?.toDate?.().toLocaleString() ?? '—'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
        )}
      </Stack>
    </AppShell>
  );
}

