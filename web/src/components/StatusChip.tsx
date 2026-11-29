import { Chip } from '@mui/material';
import { useThemeMode } from '../contexts/ThemeModeContext';
import { getOrderStatusToken } from '../theme/theme';
import type { OrderStatus } from '../types/models';

/**
 * Displays an order status using WCAG AA status tokens from design/tokens.json.
 */
export function StatusChip({ status }: { status: OrderStatus }) {
  const { mode } = useThemeMode();
  const token = getOrderStatusToken(mode, status);

  return (
    <Chip
      label={status}
      size="small"
      sx={{
        bgcolor: token.bg,
        color: token.text,
        fontWeight: 700,
      }}
    />
  );
}
