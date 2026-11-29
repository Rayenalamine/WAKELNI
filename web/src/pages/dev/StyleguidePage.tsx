import {
  Box,
  Button,
  Card,
  CardContent,
  Container,
  IconButton,
  Paper,
  Stack,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import DarkModeIcon from '@mui/icons-material/DarkMode';
import LightModeIcon from '@mui/icons-material/LightMode';
import StorefrontIcon from '@mui/icons-material/Storefront';
import { BrandLogo } from '../../components/BrandLogo';
import { EmptyState } from '../../components/EmptyState';
import { MenuItemCard } from '../../components/MenuItemCard';
import { PageHeader } from '../../components/PageHeader';
import { PriceText } from '../../components/PriceText';
import { RestaurantCard } from '../../components/RestaurantCard';
import { StatCard } from '../../components/StatCard';
import { StatusChip } from '../../components/StatusChip';
import { TableSkeleton } from '../../components/TableSkeleton';
import { useThemeMode } from '../../contexts/ThemeModeContext';
import { designTokens } from '../../theme/theme';
import type { OrderStatus } from '../../types/models';

const ALL_STATUSES: OrderStatus[] = [
  'PLACED',
  'ACCEPTED',
  'PREPARING',
  'READY',
  'PICKED_UP',
  'DELIVERED',
  'REJECTED',
  'CANCELLED',
];

/**
 * Dev-only design system styleguide (/dev/styleguide).
 * Excluded from production builds via import.meta.env.DEV in App.tsx.
 */
export function StyleguidePage() {
  const { mode, toggleMode } = useThemeMode();
  const paletteEntries = Object.entries(designTokens.colors[mode]);

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default', py: 4 }}>
      <Container maxWidth="lg">
        <Stack spacing={4}>
          <PageHeader
            title="Wakelni Design System"
            subtitle={`Active mode: ${mode.toUpperCase()} — generated from design/tokens.json`}
            action={
              <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                <BrandLogo />
                <Tooltip title="Toggle light/dark mode">
                  <IconButton aria-label="Toggle theme" onClick={toggleMode}>
                    {mode === 'light' ? <DarkModeIcon /> : <LightModeIcon />}
                  </IconButton>
                </Tooltip>
              </Stack>
            }
          />

          {/* Color Tokens */}
          <Card>
            <CardContent>
              <Typography variant="h2" gutterBottom>
                Color Tokens ({mode})
              </Typography>
              <Box
                sx={{
                  display: 'grid',
                  gridTemplateColumns: { xs: 'repeat(2, 1fr)', sm: 'repeat(4, 1fr)', md: 'repeat(7, 1fr)' },
                  gap: 2,
                }}
              >
                {paletteEntries.map(([name, value]) => (
                  <Paper key={name} variant="outlined" sx={{ p: 1.5, borderRadius: 2 }}>
                    <Box
                      sx={{
                        height: 44,
                        borderRadius: 1.5,
                        bgcolor: value,
                        border: 1,
                        borderColor: 'divider',
                        mb: 1,
                      }}
                    />
                    <Typography variant="caption" sx={{ fontWeight: 700, display: 'block' }}>
                      {name}
                    </Typography>
                    <Typography variant="caption" sx={{ color: 'text.secondary' }}>
                      {value}
                    </Typography>
                  </Paper>
                ))}
              </Box>
            </CardContent>
          </Card>

          {/* Typography Scale */}
          <Card>
            <CardContent>
              <Typography variant="h2" gutterBottom>
                Typography (Plus Jakarta Sans + Cairo)
              </Typography>
              <Stack spacing={1.5}>
                <Typography variant="h1">H1 — Wakelni Food Delivery وكلني</Typography>
                <Typography variant="h2">H2 — Djerba Restaurants & Orders</Typography>
                <Typography variant="h3">H3 — Section Heading</Typography>
                <Typography variant="body1">
                  Body — Fast, reliable local delivery across Houmt Souk, Midoun, and Ajim.
                </Typography>
                <Typography variant="caption" sx={{ color: 'text.secondary' }}>
                  Caption — Updated 2 minutes ago • <PriceText amount={12.5} />
                </Typography>
              </Stack>
            </CardContent>
          </Card>

          {/* Order Status Chips */}
          <Card>
            <CardContent>
              <Typography variant="h2" gutterBottom>
                Order Status Chips (WCAG AA)
              </Typography>
              <Stack direction="row" spacing={1} sx={{ flexWrap: 'wrap', gap: 1 }}>
                {ALL_STATUSES.map((status) => (
                  <StatusChip key={status} status={status} />
                ))}
              </Stack>
            </CardContent>
          </Card>

          {/* Buttons & Inputs */}
          <Card>
            <CardContent>
              <Typography variant="h2" gutterBottom>
                Controls (44px+ Touch Targets)
              </Typography>
              <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ alignItems: { sm: 'center' } }}>
                <Button variant="contained">Primary Action</Button>
                <Button variant="outlined">Secondary Action</Button>
                <Button variant="text" disabled>
                  Disabled
                </Button>
                <TextField label="Sample Input" size="small" placeholder="Type here..." />
              </Stack>
            </CardContent>
          </Card>

          {/* Cards & StatCard */}
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', md: 'repeat(3, 1fr)' },
              gap: 3,
            }}
          >
            <StatCard
              label="Active Restaurants"
              value={18}
              subtitle="Across Djerba"
              icon={<StorefrontIcon color="primary" />}
            />
            <RestaurantCard
              restaurant={{
                name: 'Djerba Grill',
                description: 'Fresh seafood & traditional Tunisian grill.',
                address: 'Houmt Souk, Djerba',
                location: { lat: 33.88, lng: 10.86 },
                phone: '75 650 123',
                openingHours: '09:00 - 23:00',
                active: true,
              }}
            />
            <MenuItemCard
              item={{
                name: 'Couscous Djerbien',
                description: 'Steamed semolina with fresh fish and vegetables.',
                price: 18.5,
                category: 'Main Dishes',
                available: true,
              }}
            />
          </Box>

          {/* EmptyState & TableSkeleton */}
          <Box
            sx={{
              display: 'grid',
              gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' },
              gap: 3,
            }}
          >
            <EmptyState
              title="No items found"
              description="Shared empty state component."
              action={<Button variant="outlined">Reset Filters</Button>}
            />
            <Paper variant="outlined">
              <TableSkeleton columns={3} rows={3} />
            </Paper>
          </Box>
        </Stack>
      </Container>
    </Box>
  );
}

