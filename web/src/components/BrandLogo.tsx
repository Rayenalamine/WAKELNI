import { Box, Typography } from '@mui/material';
import RestaurantMenuIcon from '@mui/icons-material/RestaurantMenu';

interface BrandLogoProps {
  compact?: boolean;
}

/**
 * Wakelni brand mark displaying the Latin name and Arabic wordmark "وكلني".
 */
export function BrandLogo({ compact = false }: BrandLogoProps) {
  return (
    <Box sx={{ display: 'inline-flex', alignItems: 'center', gap: 1.5 }}>
      <Box
        sx={{
          width: 36,
          height: 36,
          borderRadius: 2,
          bgcolor: 'primary.main',
          color: 'primary.contrastText',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          flexShrink: 0,
        }}
      >
        <RestaurantMenuIcon fontSize="small" />
      </Box>
      <Box sx={{ display: 'flex', alignItems: 'baseline', gap: 1 }}>
        <Typography variant="h3" component="span" sx={{ fontWeight: 800, letterSpacing: '-0.02em' }}>
          Wakelni
        </Typography>
        {!compact && (
          <Typography
            variant="body1"
            component="span"
            sx={{ color: 'primary.main', fontWeight: 700 }}
          >
            وكلني
          </Typography>
        )}
      </Box>
    </Box>
  );
}

