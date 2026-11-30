import { useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Container,
  Divider,
  IconButton,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import RemoveIcon from '@mui/icons-material/Remove';
import ShoppingCartIcon from '@mui/icons-material/ShoppingCart';
import { Link as RouterLink } from 'react-router-dom';
import { BrandLogo } from '../components/BrandLogo';
import { InteractiveMap } from '../components/InteractiveMap';
import { PriceText } from '../components/PriceText';
import { defaultMapProvider, type RouteResult } from '../services/mapProvider';
import {
  BABA_SLIM_BURGER_MENU,
  BABA_SLIM_LOCATIONS,
  BABA_SLIM_PIZZA_MENU,
  type VerifiedMenuItemSeed,
} from '../data/babaSlimVerifiedData';
import { DJERBA_PROSPECT_LEADS } from '../data/djerbaLeadsData';

/**
 * Interactive Browser Marketplace Preview (/explore) for QA & owner review.
 * Clearly distinguishes QA-only verified Baba Slim data (PENDING_OWNER_PERMISSION)
 * and unverified Djerba prospects from confirmed partners.
 */
export function CustomerExplorePage() {
  const [selectedRestId, setSelectedRestId] = useState(BABA_SLIM_LOCATIONS[0].id);
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('ALL');
  const [cart, setCart] = useState<Array<{ item: VerifiedMenuItemSeed; qty: number }>>([]);
  const [qaOrderPlaced, setQaOrderPlaced] = useState<string | null>(null);
  const [customerPin, setCustomerPin] = useState({ lat: 33.88, lng: 10.86 });
  const [route, setRoute] = useState<RouteResult | null>(null);

  const selectedRestaurant =
    BABA_SLIM_LOCATIONS.find((r) => r.id === selectedRestId) ?? BABA_SLIM_LOCATIONS[0];

  useEffect(() => {
    let active = true;
    defaultMapProvider.computeRoute(selectedRestaurant.location, customerPin).then((res) => {
      if (active) setRoute(res);
    });
    return () => {
      active = false;
    };
  }, [selectedRestaurant, customerPin]);

  const menu = useMemo(
    () => (selectedRestaurant.menuType === 'PIZZA' ? BABA_SLIM_PIZZA_MENU : BABA_SLIM_BURGER_MENU),
    [selectedRestaurant],
  );

  const categories = useMemo(
    () => ['ALL', ...Array.from(new Set(menu.map((m) => m.category)))],
    [menu],
  );

  const filteredMenu = useMemo(() => {
    const term = search.trim().toLowerCase();
    return menu.filter((m) => {
      const matchCat = category === 'ALL' || m.category === category;
      const matchTerm =
        !term ||
        m.name.toLowerCase().includes(term) ||
        m.description.toLowerCase().includes(term);
      return matchCat && matchTerm;
    });
  }, [menu, search, category]);

  const addToCart = (item: VerifiedMenuItemSeed) => {
    setQaOrderPlaced(null);
    setCart((prev) => {
      const found = prev.find((p) => p.item.id === item.id);
      if (found) return prev.map((p) => (p.item.id === item.id ? { ...p, qty: p.qty + 1 } : p));
      return [...prev, { item, qty: 1 }];
    });
  };

  const updateQty = (id: string, delta: number) => {
    setCart((prev) =>
      prev
        .map((p) => (p.item.id === id ? { ...p, qty: p.qty + delta } : p))
        .filter((p) => p.qty > 0),
    );
  };

  const subtotal = cart.reduce((s, c) => s + c.item.price * c.qty, 0);
  const deliveryFee = cart.length > 0 ? 2.5 : 0;
  const total = subtotal + deliveryFee;

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default', py: 3 }}>
      <Container maxWidth="xl">
        <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center', mb: 3, flexWrap: 'wrap', gap: 2 }}>
          <BrandLogo />
          <Stack direction="row" spacing={1.5}>
            <Button component={RouterLink} to="/apply" variant="outlined" size="small">
              Partner Apply
            </Button>
            <Button component={RouterLink} to="/login" variant="contained" size="small">
              Admin / Restaurant Login
            </Button>
          </Stack>
        </Stack>

        <Alert severity="info" sx={{ mb: 3 }}>
          <strong>QA Marketplace Preview:</strong> Showing verified official Baba Slim locations & menus
          (marked <code>PENDING_OWNER_PERMISSION</code> — QA simulation only, not a confirmed public partnership) plus{' '}
          {DJERBA_PROSPECT_LEADS.length} verified Djerba prospects (<code>MENU_NOT_VERIFIED</code>).
        </Alert>

        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: '2fr 1fr' }, gap: 3 }}>
          <Stack spacing={3}>
            {/* Interactive Map of Djerba Locations + Road Route */}
            <Card>
              <CardContent>
                <Stack direction={{ xs: 'column', sm: 'row' }} sx={{ justifyContent: 'space-between', alignItems: { sm: 'center' }, mb: 1.5, gap: 1 }}>
                  <Typography variant="h2">
                    Djerba & Zarzis Map ({selectedRestaurant.name})
                  </Typography>
                  <Chip
                    size="small"
                    color={route ? 'success' : 'default'}
                    label={
                      route
                        ? `OSRM Road Route: ${route.distanceKm} km · ~${route.etaMinutes} min`
                        : 'Tap map to move QA customer pin (routing unavailable)'
                    }
                  />
                </Stack>
                <InteractiveMap
                  center={selectedRestaurant.location}
                  marker={selectedRestaurant.location}
                  secondaryMarker={customerPin}
                  polyline={route?.polyline ?? []}
                  interactiveSelect
                  onSelectLocation={(loc) => setCustomerPin(loc)}
                  zoom={12}
                  height={250}
                />
              </CardContent>
            </Card>

            {/* Restaurant Selector */}
            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2 }}>
              {BABA_SLIM_LOCATIONS.map((rest) => {
                const active = rest.id === selectedRestaurant.id;
                return (
                  <Card
                    key={rest.id}
                    onClick={() => {
                      setSelectedRestId(rest.id);
                      setCategory('ALL');
                      setCart([]);
                      setQaOrderPlaced(null);
                    }}
                    sx={{
                      cursor: 'pointer',
                      borderColor: active ? 'primary.main' : 'divider',
                      borderWidth: active ? 2 : 1,
                    }}
                  >
                    <CardContent>
                      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'flex-start', gap: 1 }}>
                        <Typography variant="h3">{rest.name}</Typography>
                        <Chip label="QA Preview" size="small" color="warning" />
                      </Stack>
                      <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                        {rest.address}
                      </Typography>
                      <Typography variant="caption" color="text.secondary">
                        Tel: {rest.phone} • {rest.openingHours}
                      </Typography>
                    </CardContent>
                  </Card>
                );
              })}
            </Box>

            {/* Menu Filter + Items */}
            <Paper variant="outlined" sx={{ p: 2.5 }}>
              <Stack spacing={2}>
                <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ justifyContent: 'space-between' }}>
                  <Typography variant="h2">
                    {selectedRestaurant.name} Menu ({filteredMenu.length} items)
                  </Typography>
                  <TextField
                    size="small"
                    placeholder="Search burgers, pizzas, drinks..."
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                    sx={{ minWidth: 260 }}
                  />
                </Stack>

                <Stack direction="row" spacing={1} sx={{ flexWrap: 'wrap', gap: 1 }}>
                  {categories.map((cat) => (
                    <Chip
                      key={cat}
                      label={cat}
                      color={category === cat ? 'primary' : 'default'}
                      onClick={() => setCategory(cat)}
                    />
                  ))}
                </Stack>

                <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2 }}>
                  {filteredMenu.map((item) => (
                    <Card key={item.id} variant="outlined">
                      <CardContent>
                        <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'flex-start', gap: 1 }}>
                          <Box>
                            <Typography variant="h3" sx={{ fontSize: '1rem' }}>
                              {item.name}
                            </Typography>
                            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                              {item.description}
                            </Typography>
                          </Box>
                          <PriceText amount={item.price} sx={{ color: 'primary.main', flexShrink: 0 }} />
                        </Stack>
                        <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center', mt: 1.5, flexWrap: 'wrap', gap: 1 }}>
                          <Stack direction="row" spacing={0.5} sx={{ flexWrap: 'wrap', gap: 0.5 }}>
                            <Chip label={item.category} size="small" variant="outlined" />
                            {item.priceConflict && (
                              <Chip
                                label="Price unconfirmed on babaslim.com"
                                size="small"
                                color="warning"
                                variant="outlined"
                                title={item.priceNote ?? 'Official site omits price; QA reference price shown'}
                              />
                            )}
                          </Stack>
                          <Button size="small" variant="contained" onClick={() => addToCart(item)}>
                            Add
                          </Button>
                        </Stack>
                      </CardContent>
                    </Card>
                  ))}
                </Box>
              </Stack>
            </Paper>
          </Stack>

          {/* Cart Preview */}
          <Card sx={{ height: 'fit-content', position: { lg: 'sticky' }, top: 24 }}>
            <CardContent>
              <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 2 }}>
                <ShoppingCartIcon color="primary" />
                <Typography variant="h2">QA Cart Preview</Typography>
              </Stack>
              {qaOrderPlaced && (
                <Alert severity="success" sx={{ mb: 2 }}>
                  {qaOrderPlaced}
                </Alert>
              )}
              {cart.length === 0 ? (
                <Typography variant="body2" color="text.secondary">
                  Select items from {selectedRestaurant.name} to preview cart & COD pricing.
                </Typography>
              ) : (
                <Stack spacing={1.5}>
                  {cart.map((line) => (
                    <Stack key={line.item.id} direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
                      <Box sx={{ flex: 1 }}>
                        <Typography variant="body2" sx={{ fontWeight: 600 }}>
                          {line.item.name}
                        </Typography>
                        <PriceText amount={line.item.price * line.qty} />
                      </Box>
                      <Stack direction="row" spacing={0.5} sx={{ alignItems: 'center' }}>
                        <IconButton size="small" onClick={() => updateQty(line.item.id, -1)}>
                          <RemoveIcon fontSize="small" />
                        </IconButton>
                        <Typography>{line.qty}</Typography>
                        <IconButton size="small" onClick={() => updateQty(line.item.id, 1)}>
                          <AddIcon fontSize="small" />
                        </IconButton>
                      </Stack>
                    </Stack>
                  ))}
                  <Divider />
                  <Stack direction="row" sx={{ justifyContent: 'space-between' }}>
                    <Typography>Subtotal</Typography>
                    <PriceText amount={subtotal} />
                  </Stack>
                  <Stack direction="row" sx={{ justifyContent: 'space-between' }}>
                    <Typography>Est. Delivery (COD)</Typography>
                    <PriceText amount={deliveryFee} />
                  </Stack>
                  <Stack direction="row" sx={{ justifyContent: 'space-between' }}>
                    <Typography sx={{ fontWeight: 700 }}>Total (Cash)</Typography>
                    <PriceText amount={total} sx={{ fontWeight: 700, color: 'primary.main' }} />
                  </Stack>
                  <Button
                    variant="contained"
                    fullWidth
                    onClick={() => {
                      setQaOrderPlaced(
                        `QA simulation order previewed (${total.toFixed(3)} TND COD). Use the Android Customer app or E2E QA script for live Firestore order submission.`,
                      );
                      setCart([]);
                    }}
                  >
                    Simulate COD Checkout
                  </Button>
                </Stack>
              )}
            </CardContent>
          </Card>
        </Box>
      </Container>
    </Box>
  );
}

