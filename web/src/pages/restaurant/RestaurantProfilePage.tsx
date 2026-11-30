import { useEffect, useState, type FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import {
  Alert,
  Box,
  Button,
  Chip,
  Divider,
  FormControlLabel,
  LinearProgress,
  Paper,
  Skeleton,
  Stack,
  Switch,
  TextField,
  Typography,
} from '@mui/material';
import { AppShell } from '../../components/AppShell';
import { PageHeader } from '../../components/PageHeader';
import { useAuth } from '../../contexts/AuthContext';
import { subscribeToRestaurant, updateRestaurantProfile } from '../../services/restaurantService';
import { uploadWakelniMedia } from '../../services/storageService';
import type { Restaurant } from '../../types/models';

/**
 * Restaurant profile page:
 * Restaurant admin can manage phone, openingHours, temporary pause/close toggle,
 * prep time, and logo/cover photos via Firebase Storage.
 */
export function RestaurantProfilePage() {
  const { t } = useTranslation();
  const { user, profile } = useAuth();
  const restaurantId = profile?.restaurantId;

  const [restaurant, setRestaurant] = useState<Restaurant | null>(null);
  const [phone, setPhone] = useState('');
  const [openingHours, setOpeningHours] = useState('');
  const [isTemporarilyClosed, setIsTemporarilyClosed] = useState(false);
  const [prepTimeMinutes, setPrepTimeMinutes] = useState('25');
  const [logoUrl, setLogoUrl] = useState('');
  const [coverUrl, setCoverUrl] = useState('');
  const [uploadProgress, setUploadProgress] = useState<number | null>(null);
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
          setIsTemporarilyClosed(Boolean(data.isTemporarilyClosed));
          setPrepTimeMinutes(String(data.prepTimeMinutes ?? 25));
          setLogoUrl(data.logoUrl ?? '');
          setCoverUrl(data.coverUrl ?? data.imageUrl ?? '');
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

  const handleImageUpload = async (kind: 'logo' | 'cover', file: File | undefined) => {
    if (!file || !restaurantId || !user?.uid) return;
    setError(null);
    setSuccess(null);
    try {
      const ext = file.name.split('.').pop() ?? 'jpg';
      const uploaded = await uploadWakelniMedia({
        file,
        storagePath: `restaurants/${restaurantId}/${kind}_${Date.now()}.${ext}`,
        ownerUid: user.uid,
        restaurantId,
        kind,
        onProgress: setUploadProgress,
      });
      if (kind === 'logo') {
        setLogoUrl(uploaded.downloadUrl);
        await updateRestaurantProfile(restaurantId, phone, openingHours, { logoUrl: uploaded.downloadUrl });
      } else {
        setCoverUrl(uploaded.downloadUrl);
        await updateRestaurantProfile(restaurantId, phone, openingHours, {
          coverUrl: uploaded.downloadUrl,
          imageUrl: uploaded.downloadUrl,
        });
      }
      setSuccess(`${kind === 'logo' ? 'Logo' : 'Cover photo'} uploaded and saved.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Upload failed.');
    } finally {
      setUploadProgress(null);
    }
  };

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
      await updateRestaurantProfile(restaurantId, phone, openingHours, {
        isTemporarilyClosed,
        prepTimeMinutes: Number(prepTimeMinutes) || 25,
      });
      setSuccess('Restaurant settings updated.');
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
                  <TextField
                    label="Default Preparation Time (minutes)"
                    type="number"
                    fullWidth
                    value={prepTimeMinutes}
                    onChange={(e) => setPrepTimeMinutes(e.target.value)}
                    slotProps={{ htmlInput: { min: 5, max: 180 } }}
                  />
                  <FormControlLabel
                    control={
                      <Switch
                        checked={isTemporarilyClosed}
                        onChange={(e) => setIsTemporarilyClosed(e.target.checked)}
                        color="warning"
                      />
                    }
                    label="Temporarily pause incoming orders (Close restaurant)"
                  />

                  <Divider />

                  {uploadProgress !== null && <LinearProgress variant="determinate" value={uploadProgress} />}

                  <Stack direction="row" spacing={2} sx={{ alignItems: 'center' }}>
                    <Button variant="outlined" component="label">
                      Upload Logo
                      <input
                        type="file"
                        hidden
                        accept="image/jpeg,image/png,image/webp"
                        onChange={(e) => handleImageUpload('logo', e.target.files?.[0])}
                      />
                    </Button>
                    {logoUrl && (
                      <Typography variant="caption" color="success.main">
                        Logo uploaded
                      </Typography>
                    )}
                    <Button variant="outlined" component="label">
                      Upload Cover Photo
                      <input
                        type="file"
                        hidden
                        accept="image/jpeg,image/png,image/webp"
                        onChange={(e) => handleImageUpload('cover', e.target.files?.[0])}
                      />
                    </Button>
                    {coverUrl && (
                      <Typography variant="caption" color="success.main">
                        Cover uploaded
                      </Typography>
                    )}
                  </Stack>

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

