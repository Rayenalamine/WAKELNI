import { useEffect, useState } from 'react';
import {
  Alert,
  Card,
  CardContent,
  Chip,
  Grid,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { collection, onSnapshot } from 'firebase/firestore';
import { AppShell } from '../../components/AppShell';
import { PageHeader } from '../../components/PageHeader';
import { PriceText } from '../../components/PriceText';
import { db } from '../../config/firebase';
import { summarizeLedger } from '../../services/financialService';
import type { FinancialLedgerEntry } from '../../types/models';

export function AdminLedgerPage() {
  const [entries, setEntries] = useState<FinancialLedgerEntry[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const unsub = onSnapshot(
      collection(db, 'financialLedger'),
      (snap) => {
        setEntries(
          snap.docs.map((d) => ({
            id: d.id,
            ...(d.data() as Omit<FinancialLedgerEntry, 'id'>),
          })),
        );
      },
      (err) => setError(err.message),
    );
    return () => unsub();
  }, []);

  const summary = summarizeLedger(entries);

  return (
    <AppShell title="Financial Ledger">
      <Stack spacing={3}>
        <PageHeader
          title="Commissions, Payouts & COD Ledger"
          subtitle="Server-authoritative financial breakdown. Commissions are recognized only after COD reconciliation."
        />

        {error && <Alert severity="error">{error}</Alert>}

        <Grid container spacing={2}>
          <Grid size={{ xs: 12, sm: 4 }}>
            <Card variant="outlined">
              <CardContent>
                <Typography variant="caption" color="text.secondary">
                  Gross Order Volume
                </Typography>
                <Typography variant="h2">
                  <PriceText amount={summary.totalCustomerVolume} />
                </Typography>
              </CardContent>
            </Card>
          </Grid>
          <Grid size={{ xs: 12, sm: 4 }}>
            <Card variant="outlined">
              <CardContent>
                <Typography variant="caption" color="text.secondary">
                  Pending COD Revenue
                </Typography>
                <Typography variant="h2">
                  <PriceText amount={summary.pendingCodRevenue} />
                </Typography>
              </CardContent>
            </Card>
          </Grid>
          <Grid size={{ xs: 12, sm: 4 }}>
            <Card variant="outlined">
              <CardContent>
                <Typography variant="caption" color="text.secondary">
                  Reconciled Wakelni Revenue
                </Typography>
                <Typography variant="h2">
                  <PriceText amount={summary.reconciledRevenue} />
                </Typography>
              </CardContent>
            </Card>
          </Grid>
        </Grid>

        <Card variant="outlined">
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Order</TableCell>
                <TableCell>Subtotal</TableCell>
                <TableCell>Commission</TableCell>
                <TableCell>Restaurant Net</TableCell>
                <TableCell>Courier Payout</TableCell>
                <TableCell>Status</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {entries.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6}>
                    <Typography variant="body2" color="text.secondary">
                      No financial ledger entries recorded yet.
                    </Typography>
                  </TableCell>
                </TableRow>
              ) : (
                entries.map((e) => (
                  <TableRow key={e.id}>
                    <TableCell>#{e.orderId.slice(0, 8)}</TableCell>
                    <TableCell>
                      <PriceText amount={e.subtotal} />
                    </TableCell>
                    <TableCell>
                      <PriceText amount={e.restaurantCommission} /> ({(e.commissionRate * 100).toFixed(0)}%)
                    </TableCell>
                    <TableCell>
                      <PriceText amount={e.restaurantNet} />
                    </TableCell>
                    <TableCell>
                      <PriceText amount={e.courierPayout} />
                    </TableCell>
                    <TableCell>
                      <Chip label={e.reconciliationStatus} size="small" />
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </Card>
      </Stack>
    </AppShell>
  );
}

