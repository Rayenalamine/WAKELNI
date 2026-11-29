import { useEffect, useState, type FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import {
  Alert,
  Box,
  Button,
  Chip,
  Divider,
  Paper,
  Skeleton,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { AppShell } from '../../components/AppShell';
import { PageHeader } from '../../components/PageHeader';
import { useAuth } from '../../contexts/AuthContext';
import { subscribeToRestaurant, updateRestaurantProfile } from '../../services/restaurantService';
import type { Restaurant } from '../../types/models';

/**
 * FR-26: Restaurant profile page.
 * Restaurant admin can edit ONLY phone and openingHours; all other fields are read-only.
 */
export function RestaurantProfilePage() {
  const { t } = useTranslation();
  const { profile } = useAuth();
  const restaurantId = profile?.restaurantId;

  const [restaurant, setRestaurant] = useState<Restaurant | null>(null);
  const [phone, setPhone] = useState('');
  const [openingHours, setOpeningHours] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  useEffect(() => {
    if (!restaurantId) {
      setLoading(false);
      return;
    }

    const unsub = subscribeToRestaurant(
      restaurantId,
      (data) => {
        setRestaurant(data);
        if (data) {
          setPhone(data.phone);
          setOpeningHours(data.openingHours);
        }
        setLoading(false);
      },
      (err) => {
        setError(err.message);
        setLoading(false);
      },
    );

    return () => unsub();
  }, [restaurantId]);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    if (!restaurantId) return;

    setError(null);
    setSuccess(null);

    if (!phone.trim()) {
      setError('Phone number is required.');
      return;
    }
    if (!openingHours.trim()) {
      setError('Opening hours are required.');
      return;
    }

    setSaving(true);
    try {
      await updateRestaurantProfile(restaurantId, phone, openingHours);
      setSuccess('Restaurant contact and opening hours updated.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to update profile.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <AppShell title="Restaurant Profile">
      <Stack spacing={3}>
        <PageHeader
          title={t('restaurant.profileTitle')}
          subtitle={t('restaurant.profileSubtitle')}
        />

        {error && <Alert severity="error">{error}</Alert>}
        {success && <Alert severity="success">{success}</Alert>}

        <Paper variant="outlined" sx={{ p: 3, maxWidth: 600 }}>
          {loading ? (
            <Stack spacing={2}>
              <Skeleton variant="text" width="60%" height={32} />
              <Skeleton variant="rounded" height={56} />
              <Skeleton variant="rounded" height={56} />
            </Stack>
          ) : !restaurant ? (
            <Alert severity="warning">Restaurant document not found.</Alert>
          ) : (
            <Stack spacing={2.5}>
              <Stack direction="row" spacing={1} sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
                <Typography variant="h2">{restaurant.name}</Typography>
                <Chip
                  label={restaurant.active ? 'Active' : 'Inactive'}
                  color={restaurant.active ? 'success' : 'default'}
                  size="small"
                />
              </Stack>

              <Typography variant="body2" sx={{ color: 'text.secondary' }}>
                {restaurant.description || 'No description'}
              </Typography>
              <Typography variant="body2">
                <strong>Address:</strong> {restaurant.address || '—'}
              </Typography>
              <Typography variant="body2">
                <strong>Location:</strong> {restaurant.location?.lat}, {restaurant.location?.lng}
              </Typography>

              <Divider />

              <Box component="form" onSubmit={handleSubmit} noValidate>
                <Stack spacing={2}>
                  <TextField
                    label={t('common.phone')}
                    required
                    fullWidth
                    value={phone}
                    onChange={(e) => setPhone(e.target.value)}
                  />
                  <TextField
                    label={t('common.openingHours')}
                    required
                    fullWidth
                    placeholder="e.g. 09:00 - 23:00"
                    value={openingHours}
                    onChange={(e) => setOpeningHours(e.target.value)}
                  />
                  <Button type="submit" variant="contained" disabled={saving}>
                    {saving ? t('common.saving') : t('restaurant.saveChanges')}
                  </Button>
                </Stack>
              </Box>
            </Stack>
          )}
        </Paper>
      </Stack>
    </AppShell>
  );
}

