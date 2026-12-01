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
  FormControlLabel,
  IconButton,
  Link,
  Paper,
  Stack,
  Switch,
  TextField,
  Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import DeliveryDiningIcon from '@mui/icons-material/DeliveryDining';
import DirectionsIcon from '@mui/icons-material/Directions';
import LocalFireDepartmentIcon from '@mui/icons-material/LocalFireDepartment';
import LocationOnIcon from '@mui/icons-material/LocationOn';
import RemoveIcon from '@mui/icons-material/Remove';
import RestaurantIcon from '@mui/icons-material/Restaurant';
import ScheduleIcon from '@mui/icons-material/Schedule';
import ShoppingCartIcon from '@mui/icons-material/ShoppingCart';
import { Link as RouterLink } from 'react-router-dom';
import { signInWithEmailAndPassword } from 'firebase/auth';
import { addDoc, collection, Timestamp } from 'firebase/firestore';
import { BrandLogo } from '../components/BrandLogo';
import { InteractiveMap } from '../components/InteractiveMap';
import { PriceText } from '../components/PriceText';
import { auth, db, isQaEmulatorMode, setQaEmulatorMode } from '../config/firebase';
import { useAuth } from '../contexts/AuthContext';
import { defaultMapProvider, type RouteResult } from '../services/mapProvider';
import {
  BABA_SLIM_BURGER_MENU,
  BABA_SLIM_LOCATIONS,
  BABA_SLIM_PIZZA_MENU,
  type VerifiedMenuItemSeed,
} from '../data/babaSlimVerifiedData';
import { DJERBA_PROSPECT_LEADS } from '../data/djerbaLeadsData';

/**
 * Interactive Browser Marketplace Experience (/explore) for customer discovery,
 * menu browsing, OSRM road routing, and isolated QA Emulator order placement.
 */
export function CustomerExplorePage() {
  const { user, role } = useAuth();
  const qaMode = isQaEmulatorMode();

  const [selectedRestId, setSelectedRestId] = useState(BABA_SLIM_LOCATIONS[0].id);
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('ALL');
  const [cart, setCart] = useState<Array<{ item: VerifiedMenuItemSeed; qty: number }>>([]);
  const [qaOrderPlaced, setQaOrderPlaced] = useState<string | null>(null);
  const [qaOrderError, setQaOrderError] = useState<string | null>(null);
  const [placingOrder, setPlacingOrder] = useState(false);

  const [customerPin, setCustomerPin] = useState({ lat: 33.88, lng: 10.86 });
  const [deliveryStreet, setDeliveryStreet] = useState('Rue Habib Bourguiba, Houmt Souk');
  const [route, setRoute] = useState<RouteResult | null>(null);

  const [qaEmail, setQaEmail] = useState('');
  const [qaPassword, setQaPassword] = useState('');
  const [qaLoginBusy, setQaLoginBusy] = useState(false);
  const [qaLoginError, setQaLoginError] = useState<string | null>(null);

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

  const recommendedDishes = useMemo(() => menu.slice(0, 6), [menu]);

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
    setQaOrderError(null);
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

  const handleQaSignIn = async () => {
    setQaLoginError(null);
    setQaLoginBusy(true);
    try {
      await signInWithEmailAndPassword(auth, qaEmail.trim(), qaPassword);
    } catch (err) {
      setQaLoginError(err instanceof Error ? err.message : 'Sign-in failed');
    } finally {
      setQaLoginBusy(false);
    }
  };

  const handlePlaceQaOrder = async () => {
    setQaOrderError(null);
    setQaOrderPlaced(null);
    if (!qaMode) {
      setQaOrderPlaced(
        `QA simulation order previewed (${total.toFixed(3)} TND COD). Enable QA Emulator Mode to submit a real order into the isolated emulator.`,
      );
      setCart([]);
      return;
    }
    if (!user || role !== 'CLIENT') {
      setQaOrderError('Sign in with your QA Customer account (role CLIENT) below to submit a real order.');
      return;
    }

    setPlacingOrder(true);
    try {
      const now = Timestamp.now();
      const orderRef = await addDoc(collection(db, 'orders'), {
        clientId: user.uid,
        clientName: user.email || 'Wakelni QA Customer',
        clientPhone: '+216 20 000 001',
        restaurantId: selectedRestaurant.id,
        restaurantName: selectedRestaurant.name,
        items: cart.map((line) => ({
          menuItemId: line.item.id,
          nameSnapshot: line.item.name,
          priceSnapshot: line.item.price,
          quantity: line.qty,
          selectedOptions: [],
          specialInstructions: '',
        })),
        subtotal,
        deliveryFee,
        discount: 0,
        total,
        commissionRate: 0.15,
        commissionAmount: Number((subtotal * 0.15).toFixed(3)),
        courierId: null,
        paymentMethod: 'CASH',
        status: 'PLACED',
        deliveryAddress: {
          label: 'QA Pin',
          street: deliveryStreet,
          city: 'Houmt Souk, Djerba',
          location: customerPin,
        },
        statusHistory: [{ status: 'PLACED', at: now }],
        createdAt: now,
        updatedAt: now,
      });
      setQaOrderPlaced(
        `Order ${orderRef.id} placed (PLACED, ${total.toFixed(3)} TND COD)! Switch to Restaurant Admin (/login) to Accept → Preparing → Ready, then accept in Courier Android.`,
      );
      setCart([]);
    } catch (err) {
      setQaOrderError(err instanceof Error ? err.message : 'Failed to place order');
    } finally {
      setPlacingOrder(false);
    }
  };

  const mapsFallbackUrl = `https://www.google.com/maps/dir/?api=1&origin=${selectedRestaurant.location.lat},${selectedRestaurant.location.lng}&destination=${customerPin.lat},${customerPin.lng}`;

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default', pb: 6 }}>
      {/* Top Navigation Header */}
      <Box sx={{ bgcolor: 'background.paper', borderBottom: 1, borderColor: 'divider', py: 1.5, mb: 3 }}>
        <Container maxWidth="xl">
          <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 2 }}>
            <Stack direction="row" spacing={2} sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
              <BrandLogo />
              <Chip
                icon={<LocationOnIcon />}
                label={`Djerba · ${customerPin.lat.toFixed(4)}, ${customerPin.lng.toFixed(4)}`}
                size="small"
                variant="outlined"
                color="primary"
              />
            </Stack>

            <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', flexWrap: 'wrap' }}>
              <FormControlLabel
                control={
                  <Switch
                    size="small"
                    checked={qaMode}
                    onChange={(e) => setQaEmulatorMode(e.target.checked)}
                  />
                }
                label={
                  <Typography variant="caption" sx={{ fontWeight: 600 }}>
                    {qaMode ? 'QA Emulator (ON)' : 'Production'}
                  </Typography>
                }
              />
              <Button component={RouterLink} to="/apply" variant="outlined" size="small">
                Partner Apply
              </Button>
              <Button component={RouterLink} to="/login" variant="contained" size="small">
                Admin / Restaurant Login
              </Button>
            </Stack>
          </Stack>
        </Container>
      </Box>

      <Container maxWidth="xl">
        {/* Hero Food Delivery Banner */}
        <Paper
          sx={{
            p: { xs: 2.5, md: 3.5 },
            mb: 3,
            borderRadius: 3,
            color: '#fff',
            background: 'linear-gradient(120deg, #CF4318 0%, #E06B38 55%, #2F7D5B 100%)',
          }}
        >
          <Stack direction={{ xs: 'column', md: 'row' }} sx={{ justifyContent: 'space-between', alignItems: { md: 'center' }, gap: 2 }}>
            <Box>
              <Chip
                icon={<LocalFireDepartmentIcon sx={{ color: '#fff !important' }} />}
                label={qaMode ? 'ISOLATED QA EMULATOR SANDBOX' : 'DJERBA FOOD MARKETPLACE PREVIEW'}
                size="small"
                sx={{ bgcolor: 'rgba(255,255,255,0.2)', color: '#fff', fontWeight: 700, mb: 1 }}
              />
              <Typography variant="h1" sx={{ fontSize: { xs: '1.5rem', md: '2rem' }, color: '#fff' }}>
                Order Local Favorites in Djerba — Fast Cash on Delivery
              </Typography>
              <Typography variant="body2" sx={{ color: 'rgba(255,255,255,0.9)', mt: 0.5 }}>
                Showing verified official Baba Slim locations & menus (<code>PENDING_OWNER_PERMISSION</code>) plus{' '}
                {DJERBA_PROSPECT_LEADS.length} Djerba prospect leads (<code>MENU_NOT_VERIFIED</code>).
              </Typography>
            </Box>
            <Paper sx={{ p: 1.5, bgcolor: 'rgba(255,255,255,0.16)', color: '#fff', minWidth: 210 }}>
              <Typography variant="caption" sx={{ fontWeight: 700, display: 'block' }}>
                PROMO CODE
              </Typography>
              <Typography variant="h3" sx={{ color: '#fff' }}>
                WAKELNI10
              </Typography>
              <Typography variant="caption">10% off orders ≥ 10.000 TND</Typography>
            </Paper>
          </Stack>
        </Paper>

        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: '2fr 1fr' }, gap: 3 }}>
          <Stack spacing={3}>
            {/* Interactive Map of Djerba Locations + Road Route */}
            <Card>
              <CardContent>
                <Stack direction={{ xs: 'column', sm: 'row' }} sx={{ justifyContent: 'space-between', alignItems: { sm: 'center' }, mb: 1.5, gap: 1 }}>
                  <Typography variant="h2">
                    Djerba & Zarzis Delivery Map ({selectedRestaurant.name})
                  </Typography>
                  <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                    <Chip
                      size="small"
                      color={route ? 'success' : 'warning'}
                      label={
                        route
                          ? `OSRM Road Route: ${route.distanceKm} km · ~${route.etaMinutes} min`
                          : 'Road route unavailable (tap map to move pin)'
                      }
                    />
                    <Link
                      href={mapsFallbackUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      underline="hover"
                      sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, fontSize: '0.8rem' }}
                    >
                      <DirectionsIcon fontSize="small" />
                      Google Maps
                    </Link>
                  </Stack>
                </Stack>
                <InteractiveMap
                  center={selectedRestaurant.location}
                  marker={selectedRestaurant.location}
                  secondaryMarker={customerPin}
                  polyline={route?.polyline ?? []}
                  interactiveSelect
                  onSelectLocation={(loc) => setCustomerPin(loc)}
                  zoom={12}
                  height={260}
                />
              </CardContent>
            </Card>

            {/* Restaurant Selector Cards */}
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
                      overflow: 'hidden',
                      borderColor: active ? 'primary.main' : 'divider',
                      borderWidth: active ? 2 : 1,
                    }}
                  >
                    <Box
                      sx={{
                        height: 68,
                        px: 2,
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'space-between',
                        color: '#fff',
                        background:
                          rest.menuType === 'PIZZA'
                            ? 'linear-gradient(120deg, #2F7D5B, #4AA87D)'
                            : 'linear-gradient(120deg, #CF4318, #E87A42)',
                      }}
                    >
                      <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                        <RestaurantIcon fontSize="small" />
                        <Typography variant="subtitle2" sx={{ fontWeight: 700, color: '#fff' }}>
                          {rest.cuisineType}
                        </Typography>
                      </Stack>
                      <Chip
                        label="PENDING_OWNER_PERMISSION"
                        size="small"
                        sx={{ bgcolor: '#F4B942', color: '#1F1A17', fontWeight: 700, fontSize: '0.68rem' }}
                      />
                    </Box>
                    <CardContent>
                      <Typography variant="h3">{rest.name}</Typography>
                      <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                        {rest.address}
                      </Typography>
                      <Stack direction="row" spacing={2} sx={{ mt: 1, color: 'text.secondary', alignItems: 'center' }}>
                        <Stack direction="row" spacing={0.5} sx={{ alignItems: 'center' }}>
                          <ScheduleIcon sx={{ fontSize: 15 }} />
                          <Typography variant="caption">~20 min</Typography>
                        </Stack>
                        <Stack direction="row" spacing={0.5} sx={{ alignItems: 'center' }}>
                          <DeliveryDiningIcon sx={{ fontSize: 15 }} />
                          <Typography variant="caption">2.500 TND</Typography>
                        </Stack>
                        <Typography variant="caption">Tel: {rest.phone}</Typography>
                      </Stack>
                    </CardContent>
                  </Card>
                );
              })}
            </Box>

            {/* Recommended Dishes Strip */}
            <Paper variant="outlined" sx={{ p: 2 }}>
              <Typography variant="h2" sx={{ mb: 1.5 }}>
                Recommended Dishes — {selectedRestaurant.name}
              </Typography>
              <Stack direction="row" spacing={1.5} sx={{ overflowX: 'auto', pb: 1 }}>
                {recommendedDishes.map((dish) => (
                  <Card key={`rec_${dish.id}`} variant="outlined" sx={{ minWidth: 210, maxWidth: 220, flexShrink: 0 }}>
                    <CardContent sx={{ p: 1.5 }}>
                      <Typography variant="subtitle2" sx={{ fontWeight: 700 }} noWrap>
                        {dish.name}
                      </Typography>
                      <Typography variant="caption" color="text.secondary" sx={{ display: 'block', minHeight: 32 }}>
                        {dish.description.slice(0, 56)}...
                      </Typography>
                      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center', mt: 1 }}>
                        <PriceText amount={dish.price} sx={{ color: 'primary.main', fontWeight: 700 }} />
                        <Button size="small" variant="contained" onClick={() => addToCart(dish)}>
                          + Add
                        </Button>
                      </Stack>
                    </CardContent>
                  </Card>
                ))}
              </Stack>
            </Paper>

            {/* Menu Filter + Items */}
            <Paper variant="outlined" sx={{ p: 2.5 }}>
              <Stack spacing={2}>
                <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} sx={{ justifyContent: 'space-between' }}>
                  <Typography variant="h2">
                    Full Menu ({filteredMenu.length} items)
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
                    <Card key={item.id} variant="outlined" sx={{ overflow: 'hidden' }}>
                      {item.imageUrl ? (
                        <Box
                          component="img"
                          src={item.imageUrl}
                          alt={item.name}
                          sx={{ width: '100%', height: 140, objectFit: 'cover', display: 'block' }}
                        />
                      ) : (
                        <Box
                          sx={{
                            height: 64,
                            bgcolor: 'action.hover',
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'center',
                          }}
                        >
                          <Typography variant="caption" color="text.secondary">
                            Photo unavailable
                          </Typography>
                        </Box>
                      )}
                      <CardContent>
                        <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'flex-start', gap: 1 }}>
                          <Box>
                            <Typography variant="h3" sx={{ fontSize: '1rem' }}>
                              {item.name}
                            </Typography>
                            <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                              {item.description}
                            </Typography>
                            <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 0.5 }}>
                              <strong>Ingredients:</strong>{' '}
                              {item.ingredientsVerified && item.ingredients.length > 0
                                ? item.ingredients.join(' • ')
                                : 'Not yet verified'}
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

          {/* Sticky Cart & Checkout */}
          <Card sx={{ height: 'fit-content', position: { lg: 'sticky' }, top: 24 }}>
            <CardContent>
              <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 2 }}>
                <ShoppingCartIcon color="primary" />
                <Typography variant="h2">{qaMode ? 'QA Order Cart' : 'QA Cart Preview'}</Typography>
              </Stack>

              {qaMode && (!user || role !== 'CLIENT') && (
                <Paper variant="outlined" sx={{ p: 1.5, mb: 2, bgcolor: 'background.default' }}>
                  <Typography variant="caption" sx={{ fontWeight: 700, display: 'block', mb: 1 }}>
                    Sign in as QA Customer (Emulator) to place real orders:
                  </Typography>
                  {qaLoginError && (
                    <Alert severity="error" sx={{ mb: 1 }}>
                      {qaLoginError}
                    </Alert>
                  )}
                  <Stack spacing={1}>
                    <TextField
                      size="small"
                      label="Customer Email"
                      value={qaEmail}
                      onChange={(e) => setQaEmail(e.target.value)}
                    />
                    <TextField
                      size="small"
                      type="password"
                      label="Password"
                      value={qaPassword}
                      onChange={(e) => setQaPassword(e.target.value)}
                    />
                    <Button size="small" variant="outlined" disabled={qaLoginBusy} onClick={handleQaSignIn}>
                      {qaLoginBusy ? 'Signing in...' : 'Sign In (QA Customer)'}
                    </Button>
                  </Stack>
                </Paper>
              )}

              {qaMode && user && role === 'CLIENT' && (
                <Alert severity="info" sx={{ mb: 2 }}>
                  Signed in as QA Customer: <strong>{user.email}</strong>
                </Alert>
              )}

              {qaOrderPlaced && (
                <Alert severity="success" sx={{ mb: 2 }}>
                  {qaOrderPlaced}
                </Alert>
              )}
              {qaOrderError && (
                <Alert severity="error" sx={{ mb: 2 }}>
                  {qaOrderError}
                </Alert>
              )}

              {cart.length === 0 ? (
                <Typography variant="body2" color="text.secondary">
                  Select items from {selectedRestaurant.name} to build your order & test COD pricing.
                </Typography>
              ) : (
                <Stack spacing={1.5}>
                  <TextField
                    size="small"
                    label="Delivery Street (Djerba)"
                    value={deliveryStreet}
                    onChange={(e) => setDeliveryStreet(e.target.value)}
                    fullWidth
                  />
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
                    <Typography>Delivery (COD)</Typography>
                    <PriceText amount={deliveryFee} />
                  </Stack>
                  <Stack direction="row" sx={{ justifyContent: 'space-between' }}>
                    <Typography sx={{ fontWeight: 700 }}>Total (Cash)</Typography>
                    <PriceText amount={total} sx={{ fontWeight: 700, color: 'primary.main' }} />
                  </Stack>
                  <Button
                    variant="contained"
                    fullWidth
                    disabled={placingOrder}
                    onClick={handlePlaceQaOrder}
                  >
                    {qaMode
                      ? placingOrder
                        ? 'Placing QA Order...'
                        : 'Place Real QA Order (COD)'
                      : 'Simulate COD Checkout'}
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
