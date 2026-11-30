import { useEffect, useState, type FormEvent } from 'react';
import {
  Alert,
  Box,
  Button,
  Paper,
  Skeleton,
  Stack,
  Switch,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';
import { collection, doc, onSnapshot, serverTimestamp, setDoc, updateDoc } from 'firebase/firestore';
import { useTranslation } from 'react-i18next';
import { AppShell } from '../../components/AppShell';
import { PageHeader } from '../../components/PageHeader';
import { PriceText } from '../../components/PriceText';
import { db } from '../../config/firebase';
import {
  calculateDeliveryFee,
  getDeliverySettings,
  saveDeliverySettings,
} from '../../services/settingsService';
import { DEFAULT_DJERBA_ZONES } from '../../services/zoneService';
import type { DeliveryZone } from '../../types/models';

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
  const [zones, setZones] = useState<DeliveryZone[]>([]);
  const [zoneBusy, setZoneBusy] = useState(false);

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

    const unsubZones = onSnapshot(
      collection(db, 'deliveryZones'),
      (snap) => {
        setZones(snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<DeliveryZone, 'id'>) })));
      },
      (err) => setError(err.message),
    );
    return () => unsubZones();
  }, []);

  const handleSeedZones = async () => {
    setZoneBusy(true);
    setError(null);
    try {
      for (const z of DEFAULT_DJERBA_ZONES) {
        if (!z.id) continue;
        await setDoc(doc(db, 'deliveryZones', z.id), {
          name: z.name,
          center: z.center,
          radiusKm: z.radiusKm,
          active: z.active,
          updatedAt: serverTimestamp(),
        });
      }
      setSuccess('Default Djerba delivery zones seeded.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to seed delivery zones.');
    } finally {
      setZoneBusy(false);
    }
  };

  const handleToggleZone = async (zone: DeliveryZone) => {
    if (!zone.id) return;
    try {
      await updateDoc(doc(db, 'deliveryZones', zone.id), { active: !zone.active });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to toggle zone.');
    }
  };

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

        <Paper variant="outlined" sx={{ p: 3 }}>
          <Stack
            direction={{ xs: 'column', sm: 'row' }}
            sx={{ justifyContent: 'space-between', alignItems: { sm: 'center' }, mb: 2, gap: 1 }}
          >
            <Box>
              <Typography variant="h2">Djerba Delivery Zones</Typography>
              <Typography variant="body2" color="text.secondary">
                Operational coverage zones used for service-area checks across Djerba.
              </Typography>
            </Box>
            <Button variant="outlined" onClick={handleSeedZones} disabled={zoneBusy}>
              Seed Default Djerba Zones
            </Button>
          </Stack>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Zone</TableCell>
                <TableCell>Center (Lat, Lng)</TableCell>
                <TableCell>Radius (km)</TableCell>
                <TableCell>Active</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {zones.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4}>
                    <Typography variant="body2" color="text.secondary">
                      No custom zones stored yet. Click "Seed Default Djerba Zones" to initialize Houmt Souk, Midoun, and Aghir/Ajim.
                    </Typography>
                  </TableCell>
                </TableRow>
              ) : (
                zones.map((z) => (
                  <TableRow key={z.id}>
                    <TableCell>{z.name}</TableCell>
                    <TableCell>
                      {z.center.lat.toFixed(4)}, {z.center.lng.toFixed(4)}
                    </TableCell>
                    <TableCell>{z.radiusKm} km</TableCell>
                    <TableCell>
                      <Switch checked={z.active} onChange={() => handleToggleZone(z)} size="small" />
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </Paper>
      </Stack>
    </AppShell>
  );
}
