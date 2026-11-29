import { Box, Card, CardContent, Chip, Stack, Typography } from '@mui/material';
import StorefrontIcon from '@mui/icons-material/Storefront';
import type { Restaurant } from '../types/models';

interface RestaurantCardProps {
  restaurant: Restaurant;
}

/**
 * Displays a restaurant summary card with an image or theme-gradient placeholder.
 */
export function RestaurantCard({ restaurant }: RestaurantCardProps) {
  return (
    <Card sx={{ overflow: 'hidden', height: '100%', display: 'flex', flexDirection: 'column' }}>
      {restaurant.imageUrl ? (
        <Box
          component="img"
          src={restaurant.imageUrl}
          alt={restaurant.name}
          sx={{ width: '100%', height: 140, objectFit: 'cover' }}
        />
      ) : (
        <Box
          sx={{
            height: 140,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            background: (theme) =>
              `linear-gradient(135deg, ${theme.palette.primary.main} 0%, ${theme.palette.warning.main} 100%)`,
            color: 'primary.contrastText',
          }}
        >
          <StorefrontIcon sx={{ fontSize: 44 }} />
        </Box>
      )}
      <CardContent sx={{ flexGrow: 1 }}>
        <Stack direction="row" spacing={1} sx={{ justifyContent: 'space-between', alignItems: 'center', mb: 1 }}>
          <Typography variant="h3" noWrap>
            {restaurant.name}
          </Typography>
          <Chip
            label={restaurant.active ? 'Active' : 'Inactive'}
            color={restaurant.active ? 'success' : 'default'}
            size="small"
          />
        </Stack>
        <Typography variant="body2" sx={{ color: 'text.secondary', mb: 1 }}>
          {restaurant.description || 'No description provided.'}
        </Typography>
        <Typography variant="caption" sx={{ color: 'text.secondary', display: 'block' }}>
          {restaurant.address} • {restaurant.openingHours}
        </Typography>
      </CardContent>
    </Card>
  );
}

