import { useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  Alert,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControlLabel,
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
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import HistoryIcon from '@mui/icons-material/History';
import LockResetIcon from '@mui/icons-material/LockReset';
import { AppShell } from '../../components/AppShell';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { EmptyState } from '../../components/EmptyState';
import { PageHeader } from '../../components/PageHeader';
import { PriceText } from '../../components/PriceText';
import { StatusChip } from '../../components/StatusChip';
import { TableSkeleton } from '../../components/TableSkeleton';
import {
  createCourierAccount,
  sendCourierPasswordReset,
  setCourierLifecycleStatus,
  subscribeToAllOrdersForCouriers,
  subscribeToCouriers,
  updateCourierProfile,
  type CourierLifecycleAction,
} from '../../services/adminUserService';
import type { Order, UserProfile } from '../../types/models';

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const PHONE_REGEX = /^\+?[0-9\s-]{8,16}$/;

type CourierFilter = 'ALL' | 'ACTIVE' | 'ONLINE' | 'OFFLINE' | 'SUSPENDED' | 'DEACTIVATED';

/**
 * Super Admin Courier Management:
 * Create couriers (Auth + Firestore COURIER profile, offline by default),
 * search/filter, edit details, activate/suspend/deactivate, reset passwords,
 * and inspect assigned deliveries & delivery history.
 */
export function CouriersPage() {
  const { t } = useTranslation();
  const [couriers, setCouriers] = useState<UserProfile[]>([]);
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState<CourierFilter>('ALL');

  // Add Courier dialog state
  const [createOpen, setCreateOpen] = useState(false);
  const [newName, setNewName] = useState('');
  const [newEmail, setNewEmail] = useState('');
  const [newPhone, setNewPhone] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [sendInviteReset, setSendInviteReset] = useState(false);
  const [creating, setCreating] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  // Edit Courier dialog state
  const [editTarget, setEditTarget] = useState<UserProfile | null>(null);
  const [editName, setEditName] = useState('');
  const [editPhone, setEditPhone] = useState('');
  const [savingEdit, setSavingEdit] = useState(false);

  // Lifecycle Confirm dialog state
  const [lifecycleTarget, setLifecycleTarget] = useState<{
    courier: UserProfile;
    action: CourierLifecycleAction;
  } | null>(null);
  const [updatingStatus, setUpdatingStatus] = useState(false);

  // Delivery History dialog state
  const [historyCourier, setHistoryCourier] = useState<UserProfile | null>(null);

  useEffect(() => {
    const unsubCouriers = subscribeToCouriers(
      (list) => {
        setCouriers(list);
        setLoading(false);
      },
      (err) => {
        setError(err.message);
        setLoading(false);
      },
    );
    const unsubOrders = subscribeToAllOrdersForCouriers(
      (list) => setOrders(list),
      () => undefined,
    );
    return () => {
      unsubCouriers();
      unsubOrders();
    };
  }, []);

  const ordersByCourier = useMemo(() => {
    const map = new Map<string, Order[]>();
    for (const o of orders) {
      if (!o.courierId) continue;
      const list = map.get(o.courierId) ?? [];
      list.push(o);
      map.set(o.courierId, list);
    }
    return map;
  }, [orders]);

  const filteredCouriers = useMemo(() => {
    const term = search.trim().toLowerCase();
    return couriers.filter((c) => {
      const matchTerm =
        !term ||
        c.name.toLowerCase().includes(term) ||
        c.email.toLowerCase().includes(term) ||
        (c.phone || '').toLowerCase().includes(term);

      const isSuspended = Boolean(c.suspended);
      const isDeactivated = c.active === false;
      const isOnline = Boolean(c.isAvailable) && !isSuspended && !isDeactivated;

      const matchFilter =
        filter === 'ALL' ||
        (filter === 'DEACTIVATED' && isDeactivated) ||
        (filter === 'SUSPENDED' && isSuspended && !isDeactivated) ||
        (filter === 'ACTIVE' && !isSuspended && !isDeactivated) ||
        (filter === 'ONLINE' && isOnline) ||
        (filter === 'OFFLINE' && !isOnline && !isSuspended && !isDeactivated);

      return matchTerm && matchFilter;
    });
  }, [couriers, search, filter]);

  const handleOpenCreate = () => {
    setNewName('');
    setNewEmail('');
    setNewPhone('');
    setNewPassword('');
    setSendInviteReset(false);
    setFormError(null);
    setCreateOpen(true);
  };

  const handleCreateCourier = async () => {
    setFormError(null);
    setError(null);
    setSuccessMsg(null);

    if (!newName.trim() || newName.trim().length < 2) {
      setFormError('Enter the courier full name (at least 2 characters).');
      return;
    }
    if (!EMAIL_REGEX.test(newEmail.trim())) {
      setFormError('Enter a valid email address.');
      return;
    }
    if (!PHONE_REGEX.test(newPhone.trim())) {
      setFormError('Enter a valid phone number (8–16 digits).');
      return;
    }
    if (!sendInviteReset && newPassword.length < 6) {
      setFormError('Temporary password must be at least 6 characters.');
      return;
    }

    setCreating(true);
    try {
      const uid = await createCourierAccount({
        name: newName,
        email: newEmail,
        phone: newPhone,
        password: newPassword,
        sendInviteReset,
      });
      setCreateOpen(false);
      setSuccessMsg(
        sendInviteReset
          ? `Courier ${newName.trim()} created (${uid.slice(0, 8)}) and password setup link sent to ${newEmail.trim()}. Initial status: Offline.`
          : `Courier ${newName.trim()} created (${uid.slice(0, 8)}) with role COURIER and initial status Offline.`,
      );
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Failed to create courier.';
      setFormError(
        msg.includes('email-already-in-use')
          ? 'An account with this email already exists.'
          : msg,
      );
    } finally {
      setCreating(false);
    }
  };

  const handleOpenEdit = (courier: UserProfile) => {
    setEditTarget(courier);
    setEditName(courier.name);
    setEditPhone(courier.phone || '');
    setFormError(null);
  };

  const handleSaveEdit = async () => {
    if (!editTarget?.id) return;
    if (!editName.trim() || !PHONE_REGEX.test(editPhone.trim())) {
      setError('Enter a valid name and phone number.');
      return;
    }
    setSavingEdit(true);
    try {
      await updateCourierProfile(editTarget.id, { name: editName, phone: editPhone });
      setEditTarget(null);
      setSuccessMsg(`Updated courier ${editName.trim()}.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to update courier.');
    } finally {
      setSavingEdit(false);
    }
  };

  const handleConfirmLifecycle = async () => {
    if (!lifecycleTarget?.courier.id) return;
    setUpdatingStatus(true);
    setError(null);
    try {
      await setCourierLifecycleStatus(lifecycleTarget.courier.id, lifecycleTarget.action);
      setSuccessMsg(
        `Courier ${lifecycleTarget.courier.name} status set to ${lifecycleTarget.action}.`,
      );
      setLifecycleTarget(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to update courier status.');
    } finally {
      setUpdatingStatus(false);
    }
  };

  const handleResetPassword = async (courier: UserProfile) => {
    if (!courier.id) return;
    setError(null);
    setSuccessMsg(null);
    try {
      await sendCourierPasswordReset(courier.id, courier.email);
      setSuccessMsg(`Password reset email sent to ${courier.email}.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to send password reset.');
    }
  };

  const historyOrders = useMemo(() => {
    if (!historyCourier?.id) return [];
    return (ordersByCourier.get(historyCourier.id) ?? []).sort(
      (a, b) => (b.createdAt?.seconds ?? 0) - (a.createdAt?.seconds ?? 0),
    );
  }, [historyCourier, ordersByCourier]);

  return (
    <AppShell title="Couriers">
      <Stack spacing={3}>
        <PageHeader
          title={t('admin.couriersTitle')}
          subtitle={t('admin.couriersSubtitle')}
          action={
            <Button variant="contained" startIcon={<AddIcon />} onClick={handleOpenCreate}>
              Add Courier
            </Button>
          }
        />

        {error && <Alert severity="error">{error}</Alert>}
        {successMsg && <Alert severity="success">{successMsg}</Alert>}

        {/* Search & Filter Controls */}
        <Paper variant="outlined" sx={{ p: 2 }}>
          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ justifyContent: 'space-between', alignItems: { md: 'center' } }}>
            <TextField
              size="small"
              placeholder="Search couriers by name, email, or phone..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              sx={{ minWidth: { xs: '100%', md: 320 } }}
            />
            <Stack direction="row" spacing={1} sx={{ flexWrap: 'wrap', gap: 1 }}>
              {(['ALL', 'ACTIVE', 'ONLINE', 'OFFLINE', 'SUSPENDED', 'DEACTIVATED'] as CourierFilter[]).map((f) => (
                <Chip
                  key={f}
                  label={f}
                  color={filter === f ? 'primary' : 'default'}
                  onClick={() => setFilter(f)}
                  size="small"
                />
              ))}
            </Stack>
          </Stack>
        </Paper>

        {loading ? (
          <Paper variant="outlined">
            <TableSkeleton columns={7} />
          </Paper>
        ) : filteredCouriers.length === 0 ? (
          <EmptyState
            title={couriers.length === 0 ? t('admin.noCouriers') : 'No matching couriers'}
            description={
              couriers.length === 0
                ? 'Click "Add Courier" to create a delivery person with role COURIER.'
                : 'Try adjusting your search or filter.'
            }
          />
        ) : (
          <TableContainer component={Paper} variant="outlined">
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>{t('common.name')}</TableCell>
                  <TableCell>{t('common.email')}</TableCell>
                  <TableCell>{t('common.phone')}</TableCell>
                  <TableCell>Availability</TableCell>
                  <TableCell>Deliveries</TableCell>
                  <TableCell>{t('common.status')}</TableCell>
                  <TableCell align="right">{t('common.actions')}</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {filteredCouriers.map((c) => {
                  const isSuspended = Boolean(c.suspended);
                  const isDeactivated = c.active === false;
                  const isOnline = Boolean(c.isAvailable) && !isSuspended && !isDeactivated;
                  const cOrders = c.id ? (ordersByCourier.get(c.id) ?? []) : [];
                  const activeCount = cOrders.filter(
                    (o) => o.status === 'READY' || o.status === 'PICKED_UP',
                  ).length;
                  const deliveredCount = cOrders.filter((o) => o.status === 'DELIVERED').length;

                  return (
                    <TableRow key={c.id}>
                      <TableCell>
                        <Typography variant="body2" sx={{ fontWeight: 600 }}>
                          {c.name}
                        </Typography>
                      </TableCell>
                      <TableCell>{c.email}</TableCell>
                      <TableCell>{c.phone || '—'}</TableCell>
                      <TableCell>
                        <Chip
                          label={isOnline ? 'Online' : 'Offline'}
                          color={isOnline ? 'success' : 'default'}
                          size="small"
                          variant="outlined"
                        />
                      </TableCell>
                      <TableCell>
                        <Typography variant="caption" sx={{ display: 'block' }}>
                          Active: <strong>{activeCount}</strong> · Done: <strong>{deliveredCount}</strong>
                        </Typography>
                      </TableCell>
                      <TableCell>
                        <Chip
                          label={
                            isDeactivated
                              ? 'Deactivated'
                              : isSuspended
                                ? t('common.suspended')
                                : t('common.active')
                          }
                          color={isDeactivated ? 'default' : isSuspended ? 'error' : 'success'}
                          size="small"
                        />
                      </TableCell>
                      <TableCell align="right">
                        <Stack direction="row" spacing={0.5} sx={{ justifyContent: 'flex-end', flexWrap: 'wrap', gap: 0.5 }}>
                          <Button
                            size="small"
                            startIcon={<HistoryIcon />}
                            onClick={() => setHistoryCourier(c)}
                          >
                            History
                          </Button>
                          <Button
                            size="small"
                            startIcon={<EditIcon />}
                            onClick={() => handleOpenEdit(c)}
                          >
                            Edit
                          </Button>
                          <Button
                            size="small"
                            startIcon={<LockResetIcon />}
                            onClick={() => handleResetPassword(c)}
                          >
                            Reset
                          </Button>
                          {isSuspended || isDeactivated ? (
                            <Button
                              size="small"
                              variant="outlined"
                              color="success"
                              onClick={() => setLifecycleTarget({ courier: c, action: 'ACTIVE' })}
                            >
                              Activate
                            </Button>
                          ) : (
                            <>
                              <Button
                                size="small"
                                variant="outlined"
                                color="warning"
                                onClick={() => setLifecycleTarget({ courier: c, action: 'SUSPENDED' })}
                              >
                                Suspend
                              </Button>
                              <Button
                                size="small"
                                variant="outlined"
                                color="error"
                                onClick={() => setLifecycleTarget({ courier: c, action: 'DEACTIVATED' })}
                              >
                                Deactivate
                              </Button>
                            </>
                          )}
                        </Stack>
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          </TableContainer>
        )}
      </Stack>

      {/* Add Courier Dialog */}
      <Dialog open={createOpen} onClose={() => !creating && setCreateOpen(false)} maxWidth="sm" fullWidth>
        <DialogTitle>Add New Courier</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            <Alert severity="info">
              Creates a Firebase Auth account and Firestore profile with role <code>COURIER</code> and initial status <strong>Offline</strong>. Your Super Admin session remains active.
            </Alert>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField
              label="Full Name"
              required
              fullWidth
              value={newName}
              onChange={(e) => setNewName(e.target.value)}
            />
            <TextField
              label="Email Address"
              type="email"
              required
              fullWidth
              value={newEmail}
              onChange={(e) => setNewEmail(e.target.value)}
            />
            <TextField
              label="Phone Number"
              required
              fullWidth
              placeholder="+216 20 123 456"
              value={newPhone}
              onChange={(e) => setNewPhone(e.target.value)}
            />
            <FormControlLabel
              control={
                <Switch
                  checked={sendInviteReset}
                  onChange={(e) => setSendInviteReset(e.target.checked)}
                />
              }
              label="Send password setup invitation email instead of temporary password"
            />
            {!sendInviteReset && (
              <TextField
                label="Temporary Password (min 6 chars)"
                type="password"
                required
                fullWidth
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
              />
            )}
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setCreateOpen(false)} disabled={creating}>
            Cancel
          </Button>
          <Button variant="contained" onClick={handleCreateCourier} disabled={creating}>
            {creating ? 'Creating...' : 'Create Courier'}
          </Button>
        </DialogActions>
      </Dialog>

      {/* Edit Courier Dialog */}
      <Dialog open={Boolean(editTarget)} onClose={() => !savingEdit && setEditTarget(null)} maxWidth="xs" fullWidth>
        <DialogTitle>Edit Courier</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            <TextField
              label="Full Name"
              fullWidth
              value={editName}
              onChange={(e) => setEditName(e.target.value)}
            />
            <TextField
              label="Phone Number"
              fullWidth
              value={editPhone}
              onChange={(e) => setEditPhone(e.target.value)}
            />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setEditTarget(null)} disabled={savingEdit}>
            Cancel
          </Button>
          <Button variant="contained" onClick={handleSaveEdit} disabled={savingEdit}>
            {savingEdit ? 'Saving...' : 'Save'}
          </Button>
        </DialogActions>
      </Dialog>

      {/* Delivery History Dialog */}
      <Dialog open={Boolean(historyCourier)} onClose={() => setHistoryCourier(null)} maxWidth="md" fullWidth>
        <DialogTitle>
          Delivery History — {historyCourier?.name}
        </DialogTitle>
        <DialogContent>
          {historyOrders.length === 0 ? (
            <Typography variant="body2" color="text.secondary" sx={{ py: 2 }}>
              No deliveries assigned to this courier yet.
            </Typography>
          ) : (
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Order</TableCell>
                  <TableCell>Restaurant</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell align="right">Fee</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {historyOrders.map((o, idx) => (
                  <TableRow key={o.id ?? `hist_${idx}`}>
                    <TableCell>{(o.id ?? '').slice(0, 8)}</TableCell>
                    <TableCell>{o.restaurantName ?? o.restaurantId}</TableCell>
                    <TableCell>
                      <StatusChip status={o.status} />
                    </TableCell>
                    <TableCell align="right">
                      <PriceText amount={o.deliveryFee} />
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setHistoryCourier(null)}>Close</Button>
        </DialogActions>
      </Dialog>

      {/* Lifecycle Confirmation Dialog */}
      <ConfirmDialog
        open={Boolean(lifecycleTarget)}
        title={
          lifecycleTarget?.action === 'ACTIVE'
            ? 'Activate Courier'
            : lifecycleTarget?.action === 'SUSPENDED'
              ? 'Suspend Courier'
              : 'Deactivate Courier'
        }
        message={
          lifecycleTarget?.action === 'ACTIVE'
            ? `Activate ${lifecycleTarget.courier.name} so they can go online and claim deliveries?`
            : lifecycleTarget?.action === 'SUSPENDED'
              ? `Suspend ${lifecycleTarget?.courier.name}? They will be forced offline and blocked from claiming orders.`
              : `Deactivate ${lifecycleTarget?.courier.name}? Their account will be marked inactive and offline.`
        }
        confirmLabel={
          lifecycleTarget?.action === 'ACTIVE'
            ? 'Activate'
            : lifecycleTarget?.action === 'SUSPENDED'
              ? 'Suspend'
              : 'Deactivate'
        }
        confirmColor={lifecycleTarget?.action === 'ACTIVE' ? 'success' : 'error'}
        loading={updatingStatus}
        onConfirm={handleConfirmLifecycle}
        onCancel={() => setLifecycleTarget(null)}
      />
    </AppShell>
  );
}
