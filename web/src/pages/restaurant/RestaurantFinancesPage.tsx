import { useEffect, useMemo, useState, type FormEvent } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Divider,
  Paper,
  Stack,
  Switch,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';
import {
  addDoc,
  collection,
  doc,
  onSnapshot,
  query,
  serverTimestamp,
  updateDoc,
  where,
} from 'firebase/firestore';
import { db } from '../../config/firebase';
import { AppShell } from '../../components/AppShell';
import { PageHeader } from '../../components/PageHeader';
import { PriceText } from '../../components/PriceText';
import { StatCard } from '../../components/StatCard';
import { useAuth } from '../../contexts/AuthContext';
import { subscribeToRestaurantOrders } from '../../services/orderService';
import type { FinancialLedgerEntry, Order, Promotion } from '../../types/models';

export function RestaurantFinancesPage() {
  const { user, profile } = useAuth();
  const restaurantId = profile?.restaurantId;

  const [orders, setOrders] = useState<Order[]>([]);
  const [ledger, setLedger] = useState<FinancialLedgerEntry[]>([]);
  const [promos, setPromos] = useState<Promotion[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const [promoCode, setPromoCode] = useState('');
  const [promoValue, setPromoValue] = useState('10');
  const [promoMinOrder, setPromoMinOrder] = useState('15');
  const [supportSubject, setSupportSubject] = useState('');
  const [supportMessage, setSupportMessage] = useState('');

  useEffect(() => {
    if (!restaurantId) return;
    const unsubOrders = subscribeToRestaurantOrders(restaurantId, setOrders, (e) => setError(e.message));
    const unsubLedger = onSnapshot(
      query(collection(db, 'financialLedger'), where('restaurantId', '==', restaurantId)),
      (snap) => {
        setLedger(
          snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<FinancialLedgerEntry, 'id'>) })),
        );
      },
      (e) => setError(e.message),
    );
    const unsubPromos = onSnapshot(
      query(collection(db, 'promotions'), where('restaurantId', '==', restaurantId)),
      (snap) => {
        setPromos(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<Promotion, 'id'>) })));
      },
      (e) => setError(e.message),
    );
    return () => {
      unsubOrders();
      unsubLedger();
      unsubPromos();
    };
  }, [restaurantId]);

  const metrics = useMemo(() => {
    const delivered = orders.filter((o) => o.status === 'DELIVERED');
    const grossSales = delivered.reduce((s, o) => s + (o.subtotal ?? 0), 0);
    const totalCommission = ledger.reduce((s, l) => s + (l.restaurantCommission ?? 0), 0);
    const netEarnings = ledger.reduce((s, l) => s + (l.restaurantNet ?? 0), 0);
    return {
      deliveredCount: delivered.length,
      grossSales,
      totalCommission,
      netEarnings,
    };
  }, [orders, ledger]);

  const handleCreatePromo = async (e: FormEvent) => {
    e.preventDefault();
    if (!restaurantId || !promoCode.trim()) return;
    setError(null);
    setSuccess(null);
    try {
      await addDoc(collection(db, 'promotions'), {
        code: promoCode.trim().toUpperCase(),
        restaurantId,
        discountType: 'PERCENT',
        discountValue: Number(promoValue) || 10,
        minOrderAmount: Number(promoMinOrder) || 0,
        active: true,
        createdAt: serverTimestamp(),
      });
      setPromoCode('');
      setSuccess('Promotion created.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create promotion.');
    }
  };

  const handleTogglePromo = async (promo: Promotion) => {
    if (!promo.id) return;
    await updateDoc(doc(db, 'promotions', promo.id), { active: !promo.active });
  };

  const handleSupportSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!user?.uid || !restaurantId || !supportSubject.trim() || !supportMessage.trim()) return;
    setError(null);
    setSuccess(null);
    try {
      await addDoc(collection(db, 'supportCases'), {
        restaurantId,
        reporterUid: user.uid,
        reporterRole: 'RESTAURANT_ADMIN',
        subject: supportSubject.trim(),
        message: supportMessage.trim(),
        status: 'OPEN',
        createdAt: serverTimestamp(),
      });
      setSupportSubject('');
      setSupportMessage('');
      setSuccess('Support ticket sent to Wakelni operations.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to submit support ticket.');
    }
  };

  return (
    <AppShell title="Finances, Promotions & Support">
      <Stack spacing={3}>
        <PageHeader
          title="Finances, Promotions & Support"
          subtitle="Restaurant sales analytics, commission statements, promo codes, and Wakelni support."
        />

        {error && <Alert severity="error">{error}</Alert>}
        {success && <Alert severity="success">{success}</Alert>}

        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(4, 1fr)' },
            gap: 2,
          }}
        >
          <StatCard label="Delivered Orders" value={metrics.deliveredCount} />
          <StatCard label="Gross Food Sales" value={`${metrics.grossSales.toFixed(3)} TND`} />
          <StatCard label="Wakelni Commission" value={`${metrics.totalCommission.toFixed(3)} TND`} />
          <StatCard label="Net Earnings" value={`${metrics.netEarnings.toFixed(3)} TND`} />
        </Box>

        <Paper variant="outlined" sx={{ p: 2.5 }}>
          <Typography variant="h2" sx={{ mb: 2 }}>
            Settlement Ledger
          </Typography>
          {ledger.length === 0 ? (
            <Typography variant="body2" color="text.secondary">
              No settlement entries recorded yet. Entries are generated when deliveries complete.
            </Typography>
          ) : (
            <TableContainer>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Order</TableCell>
                    <TableCell align="right">Subtotal</TableCell>
                    <TableCell align="right">Commission</TableCell>
                    <TableCell align="right">Net</TableCell>
                    <TableCell>Status</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {ledger.map((row) => (
                    <TableRow key={row.id ?? row.orderId}>
                      <TableCell>#{row.orderId.slice(0, 8)}</TableCell>
                      <TableCell align="right"><PriceText amount={row.subtotal} /></TableCell>
                      <TableCell align="right"><PriceText amount={row.restaurantCommission} /></TableCell>
                      <TableCell align="right"><PriceText amount={row.restaurantNet} /></TableCell>
                      <TableCell><Chip size="small" label={row.reconciliationStatus} /></TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </Paper>

        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2 }}>
          <Card variant="outlined">
            <CardContent>
              <Typography variant="h2" sx={{ mb: 2 }}>
                Restaurant Promotions
              </Typography>
              <Box component="form" onSubmit={handleCreatePromo}>
                <Stack spacing={1.5}>
                  <TextField
                    label="Promo Code"
                    placeholder="DJERBA10"
                    value={promoCode}
                    onChange={(e) => setPromoCode(e.target.value)}
                    required
                    size="small"
                  />
                  <Stack direction="row" spacing={1.5}>
                    <TextField
                      label="Discount (%)"
                      type="number"
                      value={promoValue}
                      onChange={(e) => setPromoValue(e.target.value)}
                      size="small"
                      fullWidth
                    />
                    <TextField
                      label="Min Order (TND)"
                      type="number"
                      value={promoMinOrder}
                      onChange={(e) => setPromoMinOrder(e.target.value)}
                      size="small"
                      fullWidth
                    />
                  </Stack>
                  <Button type="submit" variant="contained">
                    Create Promotion
                  </Button>
                </Stack>
              </Box>
              <Divider sx={{ my: 2 }} />
              <Stack spacing={1}>
                {promos.map((p) => (
                  <Stack
                    key={p.id}
                    direction="row"
                    alignItems="center"
                    justifyContent="space-between"
                  >
                    <Typography variant="body2">
                      <strong>{p.code}</strong> · {p.discountValue}% off (min {p.minOrderAmount} TND)
                    </Typography>
                    <Switch checked={p.active} onChange={() => handleTogglePromo(p)} size="small" />
                  </Stack>
                ))}
              </Stack>
            </CardContent>
          </Card>

          <Card variant="outlined">
            <CardContent>
              <Typography variant="h2" sx={{ mb: 2 }}>
                Contact Wakelni Support
              </Typography>
              <Box component="form" onSubmit={handleSupportSubmit}>
                <Stack spacing={1.5}>
                  <TextField
                    label="Subject"
                    value={supportSubject}
                    onChange={(e) => setSupportSubject(e.target.value)}
                    required
                    size="small"
                  />
                  <TextField
                    label="Message"
                    multiline
                    rows={3}
                    value={supportMessage}
                    onChange={(e) => setSupportMessage(e.target.value)}
                    required
                  />
                  <Button type="submit" variant="outlined">
                    Send Support Ticket
                  </Button>
                </Stack>
              </Box>
            </CardContent>
          </Card>
        </Box>
      </Stack>
    </AppShell>
  );
}

