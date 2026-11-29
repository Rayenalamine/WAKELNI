import { Typography, type TypographyProps } from '@mui/material';

interface PriceTextProps extends Omit<TypographyProps, 'children'> {
  amount: number;
  currency?: string;
}

/**
 * Formats a monetary value in Tunisian Dinars with 3 decimal places (e.g. 12.500 TND).
 */
export function PriceText({ amount, currency = 'TND', ...props }: PriceTextProps) {
  const formatted = Number.isFinite(amount) ? amount.toFixed(3) : '0.000';
  return (
    <Typography component="span" sx={{ fontWeight: 700, fontVariantNumeric: 'tabular-nums' }} {...props}>
      {formatted} {currency}
    </Typography>
  );
}

