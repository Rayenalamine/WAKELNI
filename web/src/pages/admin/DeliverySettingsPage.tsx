import { useEffect, useState, type FormEvent } from 'react';
import {
  Alert,
  Box,
  Button,
  Paper,
  Skeleton,
  Stack,
  TextField,
} from '@mui/material';
import { useTranslation } from 'react-i18next';
import { AppShell } from '../../components/AppShell';
import { PageHeader } from '../../components/PageHeader';
import { PriceText } from '../../components/PriceText';
import {
  calculateDeliveryFee,
  getDeliverySettings,
  saveDeliverySettings,
} from '../../services/settingsService';

/**
 * FR-12: Delivery fee configuration (settings/delivery) with live 5 km preview.
 */
export function DeliverySettingsPage() {
  const { t } = useTranslation();
  const [baseFee, setBaseFee] = useState('2.0');
  const [pricePerKm, setPricePerKm] = useState('0.5');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  useEffect(() => {
    getDeliverySettings()
      .then((settings) => {
        if (settings) {
          setBaseFee(String(settings.baseFee));
          setPricePerKm(String(settings.pricePerKm));
        }
      })
      .catch((err) => setError(err instanceof Error ? err.message : 'Failed to load settings.'))
      .finally(() => setLoading(false));
  }, []);

  const baseNum = Number(baseFee);
  const perKmNum = Number(pricePerKm);
  const validNumbers =
    !Number.isNaN(baseNum) && baseNum >= 0 && !Number.isNaN(perKmNum) && perKmNum >= 0;
  const previewFeeNum = validNumbers ? calculateDeliveryFee(baseNum, perKmNum, 5) : null;

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setError(null);
    setSuccess(null);

    if (!validNumbers) {
      setError('Base fee and price per km must be valid numbers >= 0.');
      return;
    }

    setSaving(true);
    try {
      await saveDeliverySettings(baseNum, perKmNum);
      setSuccess('Delivery settings saved.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save delivery settings.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <AppShell title="Delivery Fee Settings">
      <Stack spacing={3}>
        <PageHeader
          title={t('admin.deliverySettingsTitle')}
          subtitle={t('admin.deliverySettingsSubtitle')}
        />
        <Paper variant="outlined" sx={{ p: 3, maxWidth: 520 }}>

        {error && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {error}
          </Alert>
        )}
        {success && (
          <Alert severity="success" sx={{ mb: 2 }}>
            {success}
          </Alert>
        )}

        {loading ? (
          <Stack spacing={2}>
            <Skeleton variant="rounded" height={56} />
            <Skeleton variant="rounded" height={56} />
            <Skeleton variant="rounded" height={40} width={140} />
          </Stack>
        ) : (
          <Box component="form" onSubmit={handleSubmit} noValidate>
            <Stack spacing={2.5}>
              <TextField
                label={t('admin.baseFee')}
                type="number"
                slotProps={{ htmlInput: { step: '0.1', min: '0' } }}
                required
                fullWidth
                value={baseFee}
                onChange={(e) => setBaseFee(e.target.value)}
              />
              <TextField
                label={t('admin.pricePerKm')}
                type="number"
                slotProps={{ htmlInput: { step: '0.1', min: '0' } }}
                required
                fullWidth
                value={pricePerKm}
                onChange={(e) => setPricePerKm(e.target.value)}
              />
              <TextField label={t('admin.currency')} value="TND" disabled fullWidth />

              <Alert severity="info">
                A 5 km delivery costs{' '}
                {previewFeeNum !== null ? <PriceText amount={previewFeeNum} /> : <strong>—</strong>}{' '}
                (rounded to nearest 0.100).
              </Alert>

              <Button type="submit" variant="contained" disabled={saving}>
                {saving ? t('common.saving') : t('admin.saveSettings')}
              </Button>
            </Stack>
          </Box>
        )}
        </Paper>
      </Stack>
    </AppShell>
  );
}
