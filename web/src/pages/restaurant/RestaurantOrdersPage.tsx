import { useEffect, useMemo, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Divider,
  Paper,
  Stack,
  Typography,
} from '@mui/material';
import { AppShell } from '../../components/AppShell';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { EmptyState } from '../../components/EmptyState';
import { PageHeader } from '../../components/PageHeader';
import { PriceText } from '../../components/PriceText';
import { StatusChip } from '../../components/StatusChip';
import { TableSkeleton } from '../../components/TableSkeleton';
import { useAuth } from '../../contexts/AuthContext';
import { subscribeToRestaurantOrders, transitionOrder } from '../../services/orderService';
import type { Order, OrderStatus } from '../../types/models';

/**
 * FR-23 / FR-24 / FR-25: Live restaurant orders board with 4 columns:
 * New (PLACED), In progress (ACCEPTED, PREPARING), Ready (READY),
 * History (PICKED_UP, DELIVERED, REJECTED, CANCELLED).
 */
export function RestaurantOrdersPage() {
  const { t } = useTranslation();
  const { user, profile } = useAuth();
  const restaurantId = profile?.restaurantId;

  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [newOrderAlert, setNewOrderAlert] = useState(false);

  const [rejectTarget, setRejectTarget] = useState<Order | null>(null);
  const [busyOrderId, setBusyOrderId] = useState<string | null>(null);

  const knownPlacedIdsRef = useRef<Set<string>>(new Set());
  const initializedRef = useRef(false);

  useEffect(() => {
    if (!restaurantId) {
      setLoading(false);
      return;
    }

    const unsub = subscribeToRestaurantOrders(
      restaurantId,
      (list) => {
        const currentPlaced = list.filter((o) => o.status === 'PLACED' && o.id).map((o) => o.id!);
        if (!initializedRef.current) {
          knownPlacedIdsRef.current = new Set(currentPlaced);
          initializedRef.current = true;
        } else {
          const hasNew = currentPlaced.some((id) => !knownPlacedIdsRef.current.has(id));
          if (hasNew) {
            setNewOrderAlert(true);
          }
          knownPlacedIdsRef.current = new Set(currentPlaced);
        }

        setOrders(list);
        setLoading(false);
      },
      (err) => {
        setError(err.message);
        setLoading(false);
      },
    );

    return () => unsub();
  }, [restaurantId]);

  const columns = useMemo(() => {
    const placed: Order[] = [];
    const inProgress: Order[] = [];
    const ready: Order[] = [];
    const history: Order[] = [];

    for (const o of orders) {
      if (o.status === 'PLACED') placed.push(o);
      else if (o.status === 'ACCEPTED' || o.status === 'PREPARING') inProgress.push(o);
      else if (o.status === 'READY') ready.push(o);
      else history.push(o);
    }

    return [
      { key: 'new', title: t('restaurant.colNew'), items: placed },
      { key: 'progress', title: t('restaurant.colInProgress'), items: inProgress },
      { key: 'ready', title: t('restaurant.colReady'), items: ready },
      { key: 'history', title: t('restaurant.colHistory'), items: history },
    ];
  }, [orders, t]);

  const handleTransition = async (order: Order, nextStatus: OrderStatus) => {
    if (!order.id || !user?.uid) return;
    setError(null);
    setBusyOrderId(order.id);
    try {
      await transitionOrder(order.id, order.status, nextStatus, user.uid);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to update order.');
    } finally {
      setBusyOrderId(null);
    }
  };

  const handleConfirmReject = async () => {
    if (!rejectTarget) return;
    await handleTransition(rejectTarget, 'REJECTED');
    setRejectTarget(null);
  };

  return (
    <AppShell title="Live Orders">
      <Stack spacing={3}>
        <PageHeader
          title={t('restaurant.ordersTitle')}
          subtitle={t('restaurant.ordersSubtitle')}
        />

        {newOrderAlert && (
          <Alert severity="warning" onClose={() => setNewOrderAlert(false)}>
            {t('restaurant.newOrderAlert')}
          </Alert>
        )}

        {error && <Alert severity="error">{error}</Alert>}

        {loading ? (
          <Paper variant="outlined">
            <TableSkeleton columns={4} rows={4} />
          </Paper>
        ) : orders.length === 0 ? (
          <EmptyState
            title="No orders yet"
            description="Incoming orders from clients will appear here live."
          />
        ) : (
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', md: 'repeat(2, 1fr)', xl: 'repeat(4, 1fr)' },
              gap: 2.5,
              alignItems: 'start',
            }}
          >
            {columns.map((col) => (
              <Paper key={col.key} variant="outlined" sx={{ p: 2, bgcolor: 'background.paper' }}>
                <Typography variant="h3" sx={{ mb: 2 }}>
                  {col.title} ({col.items.length})
                </Typography>

                <Stack spacing={2}>
                  {col.items.length === 0 ? (
                    <Typography variant="body2" sx={{ color: 'text.secondary' }}>
                      No orders in this column.
                    </Typography>
                  ) : (
                    col.items.map((o) => {
                      const isBusy = busyOrderId === o.id;
                      return (
                        <Card key={o.id} variant="outlined">
                          <CardContent>
                            <Stack direction="row" spacing={1} sx={{ justifyContent: 'space-between', alignItems: 'center', mb: 1 }}>
                              <Typography variant="caption" sx={{ color: 'text.secondary', fontWeight: 700 }}>
                                #{o.id?.slice(0, 8)}
                              </Typography>
                              <StatusChip status={o.status} />
                            </Stack>

                            <Typography variant="body2" sx={{ fontWeight: 700 }}>
                              {o.clientName || 'Client'} • {o.clientPhone || 'No phone'}
                            </Typography>
                            <Typography variant="caption" sx={{ color: 'text.secondary', display: 'block', mb: 1 }}>
                              {o.deliveryAddress
                                ? `${o.deliveryAddress.label}: ${o.deliveryAddress.street}, ${o.deliveryAddress.city}`
                                : 'No delivery address'}
                            </Typography>

                            <Divider sx={{ my: 1 }} />

                            <Stack spacing={0.5} sx={{ mb: 1 }}>
                              {o.items?.map((item, idx) => (
                                <Typography key={idx} variant="body2">
                                  {item.quantity}x {item.nameSnapshot}
                                </Typography>
                              ))}
                            </Stack>

                            <Divider sx={{ my: 1 }} />

                            <Stack direction="row" sx={{ justifyContent: 'space-between' }}>
                              <Typography variant="caption" sx={{ color: 'text.secondary' }}>
                                Delivery: <PriceText amount={o.deliveryFee ?? 0} />
                              </Typography>
                              <Typography variant="body2" sx={{ fontWeight: 700 }}>
                                Total: <PriceText amount={o.total ?? 0} />
                              </Typography>
                            </Stack>

                            <Typography variant="caption" sx={{ color: 'text.secondary', display: 'block', mt: 0.5 }}>
                              {o.createdAt?.toDate?.().toLocaleString() ?? 'Just now'}
                            </Typography>

                            {/* Lifecycle action buttons */}
                            {o.status === 'PLACED' && (
                              <Stack direction="row" spacing={1} sx={{ mt: 2 }}>
                                <Button
                                  variant="contained"
                                  size="small"
                                  fullWidth
                                  disabled={isBusy}
                                  onClick={() => handleTransition(o, 'ACCEPTED')}
                                >
                                  {t('restaurant.accept')}
                                </Button>
                                <Button
                                  variant="outlined"
                                  color="error"
                                  size="small"
                                  fullWidth
                                  disabled={isBusy}
                                  onClick={() => setRejectTarget(o)}
                                >
                                  {t('restaurant.reject')}
                                </Button>
                              </Stack>
                            )}

                            {o.status === 'ACCEPTED' && (
                              <Button
                                variant="contained"
                                size="small"
                                fullWidth
                                sx={{ mt: 2 }}
                                disabled={isBusy}
                                onClick={() => handleTransition(o, 'PREPARING')}
                              >
                                {t('restaurant.markPreparing')}
                              </Button>
                            )}

                            {o.status === 'PREPARING' && (
                              <Button
                                variant="contained"
                                color="secondary"
                                size="small"
                                fullWidth
                                sx={{ mt: 2 }}
                                disabled={isBusy}
                                onClick={() => handleTransition(o, 'READY')}
                              >
                                {t('restaurant.markReady')}
                              </Button>
                            )}
                          </CardContent>
                        </Card>
                      );
                    })
                  )}
                </Stack>
              </Paper>
            ))}
          </Box>
        )}
      </Stack>

      <ConfirmDialog
        open={Boolean(rejectTarget)}
        title="Reject Order"
        message={`Reject order #${rejectTarget?.id?.slice(0, 8)}? This cannot be undone.`}
        confirmLabel="Reject"
        confirmColor="error"
        loading={Boolean(busyOrderId)}
        onConfirm={handleConfirmReject}
        onCancel={() => setRejectTarget(null)}
      />
    </AppShell>
  );
}

