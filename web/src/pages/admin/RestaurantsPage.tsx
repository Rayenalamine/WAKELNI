import { useEffect, useMemo, useState, type FormEvent } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControl,
  IconButton,
  InputLabel,
  MenuItem,
  Paper,
  Select,
  Stack,
  Switch,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import ManageAccountsIcon from '@mui/icons-material/ManageAccounts';
import { useTranslation } from 'react-i18next';
import { AppShell } from '../../components/AppShell';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { EmptyState } from '../../components/EmptyState';
import { PageHeader } from '../../components/PageHeader';
import { RestaurantAdminsDialog } from '../../components/RestaurantAdminsDialog';
import { TableSkeleton } from '../../components/TableSkeleton';
import {
  createRestaurant,
  setRestaurantActive,
  subscribeToRestaurants,
  updateRestaurant,
} from '../../services/restaurantService';
import type { Restaurant } from '../../types/models';

interface RestaurantFormState {
  name: string;
  description: string;
  address: string;
  phone: string;
  openingHours: string;
  imageUrl: string;
  lat: string;
  lng: string;
}

const EMPTY_FORM: RestaurantFormState = {
  name: '',
  description: '',
  address: '',
  phone: '',
  openingHours: '',
  imageUrl: '',
  lat: '33.88',
  lng: '10.86',
};

function isValidHttpsUrl(value: string): boolean {
  try {
    const parsed = new URL(value);
    return parsed.protocol === 'https:';
  } catch {
    return false;
  }
}

/**
 * FR-10 & FR-11: Company restaurant management and restaurant admin provisioning.
 */
export function RestaurantsPage() {
  const { t } = useTranslation();
  const [restaurants, setRestaurants] = useState<Restaurant[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL');

  // Create/Edit dialog state
  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<Restaurant | null>(null);
  const [form, setForm] = useState<RestaurantFormState>(EMPTY_FORM);
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  // Confirm activate/deactivate dialog state
  const [toggleTarget, setToggleTarget] = useState<Restaurant | null>(null);
  const [toggling, setToggling] = useState(false);

  // Restaurant admins panel target
  const [adminsTarget, setAdminsTarget] = useState<Restaurant | null>(null);

  useEffect(() => {
    const unsubscribe = subscribeToRestaurants(
      (list) => {
        setRestaurants(list);
        setLoading(false);
      },
      (err) => {
        setError(err.message);
        setLoading(false);
      },
    );
    return () => unsubscribe();
  }, []);

  const filtered = useMemo(() => {
    const term = search.trim().toLowerCase();
    return restaurants.filter((r) => {
      if (statusFilter === 'ACTIVE' && !r.active) return false;
      if (statusFilter === 'INACTIVE' && r.active) return false;
      if (!term) return true;
      return (
        r.name.toLowerCase().includes(term) ||
        r.address.toLowerCase().includes(term) ||
        r.phone.toLowerCase().includes(term)
      );
    });
  }, [restaurants, search, statusFilter]);

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setFormError(null);
    setDialogOpen(true);
  };

  const openEdit = (r: Restaurant) => {
    setEditing(r);
    setForm({
      name: r.name,
      description: r.description,
      address: r.address,
      phone: r.phone,
      openingHours: r.openingHours,
      imageUrl: r.imageUrl ?? '',
      lat: String(r.location?.lat ?? 33.88),
      lng: String(r.location?.lng ?? 10.86),
    });
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSave = async (event: FormEvent) => {
    event.preventDefault();
    setFormError(null);

    if (!form.name.trim()) {
      setFormError('Restaurant name is required.');
      return;
    }

    const latNum = Number(form.lat);
    const lngNum = Number(form.lng);
    if (Number.isNaN(latNum) || latNum < -90 || latNum > 90) {
      setFormError('Latitude must be a number between -90 and 90.');
      return;
    }
    if (Number.isNaN(lngNum) || lngNum < -180 || lngNum > 180) {
      setFormError('Longitude must be a number between -180 and 180.');
      return;
    }

    if (form.imageUrl.trim() && !isValidHttpsUrl(form.imageUrl.trim())) {
      setFormError('Image URL must be a valid https:// URL.');
      return;
    }

    setSaving(true);
    try {
      const payload = {
        name: form.name,
        description: form.description,
        address: form.address,
        phone: form.phone,
        openingHours: form.openingHours,
        imageUrl: form.imageUrl,
        location: { lat: latNum, lng: lngNum },
      };

      if (editing?.id) {
        await updateRestaurant(editing.id, payload);
      } else {
        await createRestaurant(payload);
      }
      setDialogOpen(false);
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Failed to save restaurant.');
    } finally {
      setSaving(false);
    }
  };

  const handleConfirmToggle = async () => {
    if (!toggleTarget?.id) return;
    setToggling(true);
    try {
      await setRestaurantActive(toggleTarget.id, !toggleTarget.active);
      setToggleTarget(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to update restaurant status.');
    } finally {
      setToggling(false);
    }
  };

  return (
    <AppShell title="Restaurants">
      <Stack spacing={3}>
        <PageHeader
          title={t('admin.restaurantsTitle')}
          subtitle={t('admin.restaurantsSubtitle')}
          action={
            <Button variant="contained" startIcon={<AddIcon />} onClick={openCreate}>
              {t('admin.addRestaurant')}
            </Button>
          }
        />

        {error && <Alert severity="error">{error}</Alert>}

        <Paper variant="outlined" sx={{ p: 2 }}>
          <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
            <TextField
              label={t('admin.searchRestaurants')}
              size="small"
              fullWidth
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
            <FormControl size="small" sx={{ minWidth: 160 }}>
              <InputLabel>{t('common.status')}</InputLabel>
              <Select
                label={t('common.status')}
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value as 'ALL' | 'ACTIVE' | 'INACTIVE')}
              >
                <MenuItem value="ALL">{t('common.all')}</MenuItem>
                <MenuItem value="ACTIVE">{t('common.active')}</MenuItem>
                <MenuItem value="INACTIVE">{t('common.inactive')}</MenuItem>
              </Select>
            </FormControl>
          </Stack>
        </Paper>

        {loading ? (
          <Paper variant="outlined">
            <TableSkeleton columns={6} />
          </Paper>
        ) : filtered.length === 0 ? (
          <EmptyState
            title={t('admin.noRestaurants')}
            description={t('admin.noRestaurantsDesc')}
            action={
              <Button variant="outlined" startIcon={<AddIcon />} onClick={openCreate}>
                {t('admin.addRestaurant')}
              </Button>
            }
          />
        ) : (
          <TableContainer component={Paper} variant="outlined">
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>{t('common.name')}</TableCell>
                  <TableCell>{t('common.address')}</TableCell>
                  <TableCell>{t('common.phone')}</TableCell>
                  <TableCell>{t('common.openingHours')}</TableCell>
                  <TableCell>{t('common.active')}</TableCell>
                  <TableCell align="right">{t('common.actions')}</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {filtered.map((r) => (
                  <TableRow key={r.id}>
                    <TableCell>
                      <Typography sx={{ fontWeight: 600 }}>{r.name}</Typography>
                      <Typography variant="caption" color="text.secondary">
                        {r.description}
                      </Typography>
                    </TableCell>
                    <TableCell>{r.address || '—'}</TableCell>
                    <TableCell>{r.phone || '—'}</TableCell>
                    <TableCell>{r.openingHours || '—'}</TableCell>
                    <TableCell>
                      <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                        <Switch
                          checked={r.active}
                          onChange={() => setToggleTarget(r)}
                          size="small"
                        />
                        <Chip
                          label={r.active ? 'Active' : 'Inactive'}
                          color={r.active ? 'success' : 'default'}
                          size="small"
                        />
                      </Stack>
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="Restaurant admins">
                        <IconButton onClick={() => setAdminsTarget(r)} size="small">
                          <ManageAccountsIcon />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Edit restaurant">
                        <IconButton onClick={() => openEdit(r)} size="small">
                          <EditIcon />
                        </IconButton>
                      </Tooltip>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableContainer>
        )}
      </Stack>

      {/* Create / Edit Restaurant Dialog */}
      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>{editing ? t('admin.editRestaurant') : t('admin.createRestaurant')}</DialogTitle>
        <Box component="form" onSubmit={handleSave} noValidate>
          <DialogContent>
            {formError && (
              <Alert severity="error" sx={{ mb: 2 }}>
                {formError}
              </Alert>
            )}
            <Stack spacing={2}>
              <TextField
                label={t('common.name')}
                required
                fullWidth
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
              />
              <TextField
                label={t('common.description')}
                fullWidth
                multiline
                rows={2}
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
              />
              <TextField
                label={t('common.address')}
                fullWidth
                value={form.address}
                onChange={(e) => setForm({ ...form, address: e.target.value })}
              />
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                <TextField
                  label={t('common.phone')}
                  fullWidth
                  value={form.phone}
                  onChange={(e) => setForm({ ...form, phone: e.target.value })}
                />
                <TextField
                  label={t('common.openingHours')}
                  fullWidth
                  placeholder="e.g. 09:00 - 23:00"
                  value={form.openingHours}
                  onChange={(e) => setForm({ ...form, openingHours: e.target.value })}
                />
              </Stack>
              <TextField
                label={t('common.imageUrl')}
                fullWidth
                placeholder="https://example.com/photo.jpg"
                value={form.imageUrl}
                onChange={(e) => setForm({ ...form, imageUrl: e.target.value })}
              />
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                <TextField
                  label="Latitude"
                  type="number"
                  fullWidth
                  placeholder="33.88"
                  helperText="Approximate Djerba hint: 33.88"
                  value={form.lat}
                  onChange={(e) => setForm({ ...form, lat: e.target.value })}
                />
                <TextField
                  label="Longitude"
                  type="number"
                  fullWidth
                  placeholder="10.86"
                  helperText="Approximate Djerba hint: 10.86"
                  value={form.lng}
                  onChange={(e) => setForm({ ...form, lng: e.target.value })}
                />
              </Stack>
            </Stack>
          </DialogContent>
          <DialogActions>
            <Button onClick={() => setDialogOpen(false)} disabled={saving}>
              Cancel
            </Button>
            <Button type="submit" variant="contained" disabled={saving}>
              {saving ? 'Saving...' : 'Save'}
            </Button>
          </DialogActions>
        </Box>
      </Dialog>

      {/* Deactivate / Reactivate Confirm Dialog */}
      <ConfirmDialog
        open={Boolean(toggleTarget)}
        title={toggleTarget?.active ? 'Deactivate Restaurant' : 'Activate Restaurant'}
        message={
          toggleTarget?.active
            ? `Deactivate "${toggleTarget.name}"? Customers will no longer see it as active.`
            : `Reactivate "${toggleTarget?.name}"?`
        }
        confirmLabel={toggleTarget?.active ? 'Deactivate' : 'Activate'}
        confirmColor={toggleTarget?.active ? 'warning' : 'success'}
        loading={toggling}
        onConfirm={handleConfirmToggle}
        onCancel={() => setToggleTarget(null)}
      />

      {/* Restaurant Admins Panel */}
      <RestaurantAdminsDialog
        restaurant={adminsTarget}
        onClose={() => setAdminsTarget(null)}
      />
    </AppShell>
  );
}
