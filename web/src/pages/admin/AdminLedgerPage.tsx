import { useEffect, useState } from 'react';
import {
  Alert,
  Button,
  Card,
  CardContent,
  Chip,
  Grid,
  Stack,
  Tab,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Tabs,
  Typography,
} from '@mui/material';
import { addDoc, collection, doc, onSnapshot, serverTimestamp, updateDoc } from 'firebase/firestore';
import { AppShell } from '../../components/AppShell';
import { PageHeader } from '../../components/PageHeader';
import { PriceText } from '../../components/PriceText';
import { db } from '../../config/firebase';
import { useAuth } from '../../contexts/AuthContext';
import { summarizeLedger } from '../../services/financialService';
import type { FinancialLedgerEntry, SupportCase } from '../../types/models';

interface AuditLogItem {
  id: string;
  actorUid?: string;
  action?: string;
  targetType?: string;
  targetId?: string;
  createdAt?: { toDate?: () => Date };
}

export function AdminLedgerPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState(0);
  const [entries, setEntries] = useState<FinancialLedgerEntry[]>([]);
  const [supportCases, setSupportCases] = useState<SupportCase[]>([]);
  const [auditLogs, setAuditLogs] = useState<AuditLogItem[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);

  useEffect(() => {
    const unsubLedger = onSnapshot(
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
    const unsubSupport = onSnapshot(
      collection(db, 'supportCases'),
      (snap) => {
        setSupportCases(
          snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<SupportCase, 'id'>) })),
        );
      },
      (err) => setError(err.message),
    );
    const unsubAudit = onSnapshot(
      collection(db, 'auditLogs'),
      (snap) => {
        setAuditLogs(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<AuditLogItem, 'id'>) })));
      },
      (err) => setError(err.message),
    );
    return () => {
      unsubLedger();
      unsubSupport();
      unsubAudit();
    };
  }, []);

  const handleReconcile = async (entry: FinancialLedgerEntry) => {
    if (!entry.id || !user?.uid) return;
    setError(null);
    setFeedback(null);
    try {
      await updateDoc(doc(db, 'financialLedger', entry.id), {
        reconciliationStatus: 'RECONCILED',
        reconciledBy: user.uid,
        reconciledAt: serverTimestamp(),
      });
      await addDoc(collection(db, 'auditLogs'), {
        actorUid: user.uid,
        action: 'COD_LEDGER_RECONCILED',
        targetType: 'financialLedger',
        targetId: entry.id,
        createdAt: serverTimestamp(),
      });
      setFeedback(`Order #${entry.orderId.slice(0, 8)} marked RECONCILED.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to reconcile.');
    }
  };

  const handleResolveSupport = async (item: SupportCase) => {
    if (!item.id || !user?.uid) return;
    try {
      await updateDoc(doc(db, 'supportCases', item.id), {
        status: 'RESOLVED',
        resolvedBy: user.uid,
        resolvedAt: serverTimestamp(),
      });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to update support case.');
    }
  };

  const summary = summarizeLedger(entries);

  return (
    <AppShell title="Financial Ledger">
      <Stack spacing={3}>
        <PageHeader
          title="Commissions, Payouts, Support & Audit"
          subtitle="Server-authoritative financial breakdown. Commissions are recognized only after COD reconciliation."
        />

        {error && <Alert severity="error">{error}</Alert>}
        {feedback && <Alert severity="success">{feedback}</Alert>}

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

        <Tabs value={tab} onChange={(_, v) => setTab(v)}>
          <Tab label={`COD Ledger (${entries.length})`} />
          <Tab label={`Support Cases (${supportCases.length})`} />
          <Tab label={`Audit Logs (${auditLogs.length})`} />
        </Tabs>

        {tab === 0 && (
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
                  <TableCell>Action</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {entries.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={7}>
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
                      <TableCell>
                        {e.reconciliationStatus === 'PENDING_COD' && (
                          <Button size="small" variant="outlined" onClick={() => handleReconcile(e)}>
                            Mark Reconciled
                          </Button>
                        )}
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </Card>
        )}

        {tab === 1 && (
          <Card variant="outlined">
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Role</TableCell>
                  <TableCell>Subject</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell>Action</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {supportCases.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={4}>
                      <Typography variant="body2" color="text.secondary">
                        No support cases submitted.
                      </Typography>
                    </TableCell>
                  </TableRow>
                ) : (
                  supportCases.map((c) => (
                    <TableRow key={c.id}>
                      <TableCell>{c.reporterRole}</TableCell>
                      <TableCell>{c.subject ?? c.description}</TableCell>
                      <TableCell>
                        <Chip label={c.status} size="small" />
                      </TableCell>
                      <TableCell>
                        {c.status !== 'RESOLVED' && (
                          <Button size="small" onClick={() => handleResolveSupport(c)}>
                            Resolve
                          </Button>
                        )}
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </Card>
        )}

        {tab === 2 && (
          <Card variant="outlined">
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Action</TableCell>
                  <TableCell>Target</TableCell>
                  <TableCell>Actor UID</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {auditLogs.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={3}>
                      <Typography variant="body2" color="text.secondary">
                        No audit log entries recorded yet.
                      </Typography>
                    </TableCell>
                  </TableRow>
                ) : (
                  auditLogs.map((log) => (
                    <TableRow key={log.id}>
                      <TableCell>{log.action}</TableCell>
                      <TableCell>
                        {log.targetType} ({log.targetId?.slice(0, 8)})
                      </TableCell>
                      <TableCell>{log.actorUid?.slice(0, 8)}</TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </Card>
        )}
      </Stack>
    </AppShell>
  );
}

