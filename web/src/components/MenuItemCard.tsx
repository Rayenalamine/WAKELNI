import { Box, Card, CardContent, Chip, Stack, Typography } from '@mui/material';
import FastfoodIcon from '@mui/icons-material/Fastfood';
import type { MenuItem } from '../types/models';
import { PriceText } from './PriceText';

interface MenuItemCardProps {
  item: MenuItem;
}

/**
 * Displays a menu item card with TND price, availability chip, and optional image.
 */
export function MenuItemCard({ item }: MenuItemCardProps) {
  return (
    <Card sx={{ overflow: 'hidden', height: '100%', display: 'flex', flexDirection: 'column' }}>
      {item.imageUrl ? (
        <Box
          component="img"
          src={item.imageUrl}
          alt={item.name}
          sx={{ width: '100%', height: 120, objectFit: 'cover' }}
        />
      ) : (
        <Box
          sx={{
            height: 120,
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
        <Stack direction="row" spacing={1}>
          <Chip label={item.category} size="small" variant="outlined" />
          <Chip
            label={item.available ? 'Available' : 'Unavailable'}
            color={item.available ? 'success' : 'default'}
            size="small"
          />
        </Stack>
      </CardContent>
    </Card>
  );
}

