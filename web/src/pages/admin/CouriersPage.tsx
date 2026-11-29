import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  Alert,
  Button,
  Chip,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
} from '@mui/material';
import { AppShell } from '../../components/AppShell';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { EmptyState } from '../../components/EmptyState';
import { PageHeader } from '../../components/PageHeader';
import { TableSkeleton } from '../../components/TableSkeleton';
import { setUserSuspended, subscribeToCouriers } from '../../services/adminUserService';
import type { UserProfile } from '../../types/models';

/**
 * FR-13: Courier list with suspend/reactivate action.
 */
export function CouriersPage() {
  const { t } = useTranslation();
  const [couriers, setCouriers] = useState<UserProfile[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [target, setTarget] = useState<UserProfile | null>(null);
  const [updating, setUpdating] = useState(false);

  useEffect(() => {
    const unsubscribe = subscribeToCouriers(
      (list) => {
        setCouriers(list);
        setLoading(false);
      },
      (err) => {
        setError(err.message);
        setLoading(false);
      },
    );
    return () => unsubscribe();
  }, []);

  const handleConfirm = async () => {
    if (!target?.id) return;
    setUpdating(true);
    try {
      await setUserSuspended(target.id, !target.suspended);
      setTarget(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to update courier.');
    } finally {
      setUpdating(false);
    }
  };

  return (
    <AppShell title="Couriers">
      <Stack spacing={3}>
        <PageHeader
          title={t('admin.couriersTitle')}
          subtitle={t('admin.couriersSubtitle')}
        />

        {error && <Alert severity="error">{error}</Alert>}

        {loading ? (
          <Paper variant="outlined">
            <TableSkeleton columns={5} />
          </Paper>
        ) : couriers.length === 0 ? (
          <EmptyState
            title={t('admin.noCouriers')}
            description={t('admin.noCouriersDesc')}
          />
        ) : (
          <TableContainer component={Paper} variant="outlined">
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>{t('common.name')}</TableCell>
                  <TableCell>{t('common.email')}</TableCell>
                  <TableCell>{t('common.phone')}</TableCell>
                  <TableCell>{t('common.status')}</TableCell>
                  <TableCell align="right">{t('common.actions')}</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {couriers.map((c) => {
                  const isSuspended = Boolean(c.suspended);
                  return (
                    <TableRow key={c.id}>
                      <TableCell>{c.name}</TableCell>
                      <TableCell>{c.email}</TableCell>
                      <TableCell>{c.phone || '—'}</TableCell>
                      <TableCell>
                        <Chip
                          label={isSuspended ? t('common.suspended') : t('common.active')}
                          color={isSuspended ? 'error' : 'success'}
                          size="small"
                        />
                      </TableCell>
                      <TableCell align="right">
                        <Button
                          size="small"
                          variant="outlined"
                          color={isSuspended ? 'success' : 'error'}
                          onClick={() => setTarget(c)}
                        >
                          {isSuspended ? t('admin.reactivate') : t('admin.suspend')}
                        </Button>
                      </TableCell>
                    </TableRow>
                  );
                })}
              </TableBody>
            </Table>
          </TableContainer>
        )}
      </Stack>

      <ConfirmDialog
        open={Boolean(target)}
        title={target?.suspended ? 'Reactivate Courier' : 'Suspend Courier'}
        message={
          target?.suspended
            ? `Allow ${target.name} to accept deliveries again?`
            : `Suspend ${target?.name}? They will be blocked from taking deliveries.`
        }
        confirmLabel={target?.suspended ? 'Reactivate' : 'Suspend'}
        confirmColor={target?.suspended ? 'success' : 'error'}
        loading={updating}
        onConfirm={handleConfirm}
        onCancel={() => setTarget(null)}
      />
    </AppShell>
  );
}

