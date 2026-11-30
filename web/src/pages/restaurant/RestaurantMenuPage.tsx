import { useEffect, useMemo, useState, type FormEvent } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardActions,
  CardContent,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControlLabel,
  IconButton,
  Paper,
  Stack,
  Switch,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import DeleteIcon from '@mui/icons-material/Delete';
import EditIcon from '@mui/icons-material/Edit';
import FastfoodIcon from '@mui/icons-material/Fastfood';
import { useTranslation } from 'react-i18next';
import { AppShell } from '../../components/AppShell';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { EmptyState } from '../../components/EmptyState';
import { PageHeader } from '../../components/PageHeader';
import { PriceText } from '../../components/PriceText';
import { TableSkeleton } from '../../components/TableSkeleton';
import { useAuth } from '../../contexts/AuthContext';
import { uploadWakelniMedia } from '../../services/storageService';
import {
  createMenuItem,
  deleteMenuItem,
  setMenuItemAvailable,
  subscribeToMenuItems,
  updateMenuItem,
} from '../../services/menuService';
import type { MenuItem } from '../../types/models';

interface MenuFormState {
  name: string;
  description: string;
  price: string;
  category: string;
  imageUrl: string;
  available: boolean;
}

const EMPTY_FORM: MenuFormState = {
  name: '',
  description: '',
  price: '',
  category: '',
  imageUrl: '',
  available: true,
};

const PRICE_REGEX = /^\d+(\.\d{1,3})?$/;

function isValidHttpsUrl(value: string): boolean {
  try {
    return new URL(value).protocol === 'https:';
  } catch {
    return false;
  }
}

/**
 * FR-20 / FR-21 / FR-22: Menu CRUD grouped by category, with search,
 * availability toggle, optional imageUrl, and ConfirmDialog delete.
 */
export function RestaurantMenuPage() {
  const { t } = useTranslation();
  const { profile } = useAuth();
  const restaurantId = profile?.restaurantId;

  const [items, setItems] = useState<MenuItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [search, setSearch] = useState('');

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<MenuItem | null>(null);
  const [form, setForm] = useState<MenuFormState>(EMPTY_FORM);
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<MenuItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    if (!restaurantId) {
      setLoading(false);
      return;
    }
    const unsub = subscribeToMenuItems(
      restaurantId,
      (list) => {
        setItems(list);
        setLoading(false);
      },
      (err) => {
        setError(err.message);
        setLoading(false);
      },
    );
    return () => unsub();
  }, [restaurantId]);

  const groupedByCategory = useMemo(() => {
    const term = search.trim().toLowerCase();
    const filtered = items.filter((item) => {
      if (!term) return true;
      return (
        item.name.toLowerCase().includes(term) ||
        item.category.toLowerCase().includes(term) ||
        item.description.toLowerCase().includes(term)
      );
    });

    const groups = new Map<string, MenuItem[]>();
    for (const item of filtered) {
      const cat = item.category || 'Uncategorized';
      const arr = groups.get(cat) ?? [];
      arr.push(item);
      groups.set(cat, arr);
    }
    return Array.from(groups.entries()).sort(([a], [b]) => a.localeCompare(b));
  }, [items, search]);

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setFormError(null);
    setDialogOpen(true);
  };

  const openEdit = (item: MenuItem) => {
    setEditing(item);
    setForm({
      name: item.name,
      description: item.description,
      price: String(item.price),
      category: item.category,
      imageUrl: item.imageUrl ?? '',
      available: item.available,
    });
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSave = async (event: FormEvent) => {
    event.preventDefault();
    if (!restaurantId) return;
    setFormError(null);

    if (!form.name.trim()) {
      setFormError('Item name is required.');
      return;
    }
    if (!form.category.trim()) {
      setFormError('Category is required.');
      return;
    }
    const priceTrimmed = form.price.trim();
    const priceNum = Number(priceTrimmed);
    if (!PRICE_REGEX.test(priceTrimmed) || Number.isNaN(priceNum) || priceNum <= 0) {
      setFormError('Price must be > 0 TND with at most 3 decimal places (e.g. 12.500).');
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
        price: priceNum,
        category: form.category,
        imageUrl: form.imageUrl,
        available: form.available,
      };
      if (editing?.id) {
        await updateMenuItem(restaurantId, editing.id, payload);
      } else {
        await createMenuItem(restaurantId, payload);
      }
      setDialogOpen(false);
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Failed to save menu item.');
    } finally {
      setSaving(false);
    }
  };

  const handleToggleAvailable = async (item: MenuItem) => {
    if (!restaurantId || !item.id) return;
    try {
      await setMenuItemAvailable(restaurantId, item.id, !item.available);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to update availability.');
    }
  };

  const handleConfirmDelete = async () => {
    if (!restaurantId || !deleteTarget?.id) return;
    setDeleting(true);
    try {
      await deleteMenuItem(restaurantId, deleteTarget.id);
      setDeleteTarget(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to delete menu item.');
    } finally {
      setDeleting(false);
    }
  };

  return (
    <AppShell title="Menu Management">
      <Stack spacing={3}>
        <PageHeader
          title={t('restaurant.menuTitle')}
          subtitle={t('restaurant.menuSubtitle')}
          action={
            <Button variant="contained" startIcon={<AddIcon />} onClick={openCreate}>
              {t('restaurant.addMenuItem')}
            </Button>
          }
        />

        {error && <Alert severity="error">{error}</Alert>}

        <Paper variant="outlined" sx={{ p: 2 }}>
          <TextField
            label={t('restaurant.searchMenu')}
            size="small"
            fullWidth
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </Paper>

        {loading ? (
          <Paper variant="outlined">
            <TableSkeleton columns={4} />
          </Paper>
        ) : groupedByCategory.length === 0 ? (
          <EmptyState
            title={t('restaurant.noMenuItems')}
            description={t('restaurant.noMenuItemsDesc')}
            action={
              <Button variant="outlined" startIcon={<AddIcon />} onClick={openCreate}>
                {t('restaurant.addMenuItem')}
              </Button>
            }
          />
        ) : (
          <Stack spacing={4}>
            {groupedByCategory.map(([category, catItems]) => (
              <Box key={category}>
                <Typography variant="h2" sx={{ mb: 2 }}>
                  {category} ({catItems.length})
                </Typography>
                <Box
                  sx={{
                    display: 'grid',
                    gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(3, 1fr)' },
                    gap: 2.5,
                  }}
                >
                  {catItems.map((item) => (
                    <Card key={item.id} sx={{ display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
                      {item.imageUrl ? (
                        <Box
                          component="img"
                          src={item.imageUrl}
                          alt={item.name}
                          sx={{ width: '100%', height: 130, objectFit: 'cover' }}
                        />
                      ) : (
                        <Box
                          sx={{
                            height: 130,
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'center',
                            bgcolor: 'action.hover',
                            color: 'primary.main',
                          }}
                        >
                          <FastfoodIcon sx={{ fontSize: 36 }} />
                        </Box>
                      )}

                      <CardContent sx={{ flexGrow: 1 }}>
                        <Stack direction="row" spacing={1} sx={{ justifyContent: 'space-between', alignItems: 'flex-start', mb: 0.5 }}>
                          <Typography variant="h3" sx={{ fontSize: '1.05rem' }}>
                            {item.name}
                          </Typography>
                          <PriceText amount={item.price} sx={{ color: 'primary.main', flexShrink: 0 }} />
                        </Stack>
                        <Typography variant="body2" sx={{ color: 'text.secondary', mb: 1.5 }}>
                          {item.description || 'No description'}
                        </Typography>
                        <Chip
                          label={item.available ? 'Available' : 'Unavailable'}
                          color={item.available ? 'success' : 'default'}
                          size="small"
                        />
                      </CardContent>

                      <CardActions sx={{ justifyContent: 'space-between', px: 2, pb: 1.5 }}>
                        <FormControlLabel
                          control={
                            <Switch
                              checked={item.available}
                              onChange={() => handleToggleAvailable(item)}
                              size="small"
                            />
                          }
                          label="Available"
                        />
                        <Box>
                          <Tooltip title="Edit item">
                            <IconButton size="small" onClick={() => openEdit(item)}>
                              <EditIcon />
                            </IconButton>
                          </Tooltip>
                          <Tooltip title="Delete item">
                            <IconButton size="small" color="error" onClick={() => setDeleteTarget(item)}>
                              <DeleteIcon />
                            </IconButton>
                          </Tooltip>
                        </Box>
                      </CardActions>
                    </Card>
                  ))}
                </Box>
              </Box>
            ))}
          </Stack>
        )}
      </Stack>

      {/* Create / Edit Dialog */}
      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>{editing ? 'Edit Menu Item' : 'Add Menu Item'}</DialogTitle>
        <Box component="form" onSubmit={handleSave} noValidate>
          <DialogContent>
            {formError && (
              <Alert severity="error" sx={{ mb: 2 }}>
                {formError}
              </Alert>
            )}
            <Stack spacing={2}>
              <TextField
                label="Name"
                required
                fullWidth
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
              />
              <TextField
                label="Category"
                required
                fullWidth
                placeholder="e.g. Sandwiches, Drinks, Desserts"
                value={form.category}
                onChange={(e) => setForm({ ...form, category: e.target.value })}
              />
              <TextField
                label="Price (TND)"
                type="number"
                required
                fullWidth
                slotProps={{ htmlInput: { step: '0.001', min: '0.001' } }}
                helperText="Positive number with at most 3 decimals (e.g. 12.500)"
                value={form.price}
                onChange={(e) => setForm({ ...form, price: e.target.value })}
              />
              <TextField
                label="Description"
                fullWidth
                multiline
                rows={2}
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
              />
              <TextField
                label="Image URL (optional)"
                fullWidth
                placeholder="https://example.com/dish.jpg"
                value={form.imageUrl}
                onChange={(e) => setForm({ ...form, imageUrl: e.target.value })}
              />
              {restaurantId && (
                <Button variant="outlined" component="label" size="small">
                  Upload Dish Photo (Firebase Storage)
                  <input
                    type="file"
                    hidden
                    accept="image/jpeg,image/png,image/webp"
                    onChange={async (e) => {
                      const file = e.target.files?.[0];
                      if (!file || !profile?.id) return;
                      try {
                        const ext = file.name.split('.').pop() ?? 'jpg';
                        const res = await uploadWakelniMedia({
                          file,
                          storagePath: `restaurants/${restaurantId}/menu_${Date.now()}.${ext}`,
                          ownerUid: profile.id,
                          restaurantId,
                          kind: 'menuItem',
                        });
                        setForm((prev) => ({ ...prev, imageUrl: res.downloadUrl }));
                      } catch (err) {
                        setFormError(err instanceof Error ? err.message : 'Image upload failed.');
                      }
                    }}
                  />
                </Button>
              )}
              <FormControlLabel
                control={
                  <Switch
                    checked={form.available}
                    onChange={(e) => setForm({ ...form, available: e.target.checked })}
                  />
                }
                label="Available for ordering"
              />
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

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Menu Item"
        message={`Delete "${deleteTarget?.name}"? Existing orders will keep their item snapshots.`}
        confirmLabel="Delete"
        confirmColor="error"
        loading={deleting}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </AppShell>
  );
}

