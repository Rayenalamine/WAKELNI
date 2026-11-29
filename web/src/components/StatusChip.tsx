import { Chip, type ChipProps } from '@mui/material';
import type { OrderStatus } from '../types/models';

const STATUS_COLOR_MAP: Record<OrderStatus, ChipProps['color']> = {
  PLACED: 'info',
  ACCEPTED: 'primary',
  REJECTED: 'error',
  CANCELLED: 'default',
  PREPARING: 'warning',
  READY: 'secondary',
  PICKED_UP: 'info',
  DELIVERED: 'success',
};

/**
 * Displays an order status using MUI semantic palette colors.
 */
export function StatusChip({ status }: { status: OrderStatus }) {
  return <Chip label={status} color={STATUS_COLOR_MAP[status]} size="small" />;
}

