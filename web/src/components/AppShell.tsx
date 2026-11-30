import { useState, type ReactNode } from 'react';
import {
  AppBar,
  Avatar,
  Box,
  Chip,
  Divider,
  Drawer,
  IconButton,
  List,
  ListItemButton,
  ListItemIcon,
  ListItemText,
  Menu,
  MenuItem,
  Toolbar,
  Tooltip,
  Typography,
} from '@mui/material';
import DashboardIcon from '@mui/icons-material/Dashboard';
import DarkModeIcon from '@mui/icons-material/DarkMode';
import DeliveryDiningIcon from '@mui/icons-material/DeliveryDining';
import LightModeIcon from '@mui/icons-material/LightMode';
import LocalShippingIcon from '@mui/icons-material/LocalShipping';
import LogoutIcon from '@mui/icons-material/Logout';
import MenuIcon from '@mui/icons-material/Menu';
import ReceiptLongIcon from '@mui/icons-material/ReceiptLong';
import RestaurantMenuIcon from '@mui/icons-material/RestaurantMenu';
import StorefrontIcon from '@mui/icons-material/Storefront';
import AssignmentTurnedInIcon from '@mui/icons-material/AssignmentTurnedIn';
import AccountBalanceWalletIcon from '@mui/icons-material/AccountBalanceWallet';
import { Link as RouterLink, useLocation, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../contexts/AuthContext';
import { useThemeMode } from '../contexts/ThemeModeContext';
import { BrandLogo } from './BrandLogo';
import { LanguageSwitcher } from './LanguageSwitcher';

const DRAWER_WIDTH = 248;

interface AppShellProps {
  title: string;
  children: ReactNode;
}

const ADMIN_NAV_ITEMS = [
  { labelKey: 'nav.overview', path: '/admin', icon: <DashboardIcon /> },
  { labelKey: 'nav.restaurants', path: '/admin/restaurants', icon: <StorefrontIcon /> },
  { labelKey: 'Onboarding', path: '/admin/applications', icon: <AssignmentTurnedInIcon /> },
  { labelKey: 'Ledger', path: '/admin/ledger', icon: <AccountBalanceWalletIcon /> },
  { labelKey: 'nav.deliveryFee', path: '/admin/settings', icon: <LocalShippingIcon /> },
  { labelKey: 'nav.couriers', path: '/admin/couriers', icon: <DeliveryDiningIcon /> },
  { labelKey: 'nav.orders', path: '/admin/orders', icon: <ReceiptLongIcon /> },
];

const RESTAURANT_NAV_ITEMS = [
  { labelKey: 'nav.dashboard', path: '/restaurant', icon: <DashboardIcon /> },
  { labelKey: 'nav.menu', path: '/restaurant/menu', icon: <RestaurantMenuIcon /> },
  { labelKey: 'nav.orders', path: '/restaurant/orders', icon: <ReceiptLongIcon /> },
  { labelKey: 'Finances & Promos', path: '/restaurant/finances', icon: <AccountBalanceWalletIcon /> },
  { labelKey: 'nav.profile', path: '/restaurant/profile', icon: <StorefrontIcon /> },
];

/**
 * Responsive application shell with permanent sidebar on desktop,
 * temporary drawer on mobile, top bar with theme toggle, and user menu.
 */
export function AppShell({ title, children }: AppShellProps) {
  const { t } = useTranslation();
  const { profile, role, signOut } = useAuth();
  const { mode, toggleMode } = useThemeMode();
  const navigate = useNavigate();
  const location = useLocation();

  const [mobileOpen, setMobileOpen] = useState(false);
  const [menuAnchor, setMenuAnchor] = useState<null | HTMLElement>(null);

  const navItems = role === 'SUPER_ADMIN' ? ADMIN_NAV_ITEMS : RESTAURANT_NAV_ITEMS;

  const handleLogout = async () => {
    setMenuAnchor(null);
    await signOut();
    navigate('/login', { replace: true });
  };

  const drawerContent = (
    <Box sx={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <Box sx={{ p: 2.5 }}>
        <BrandLogo />
      </Box>
      <Divider />
      <List sx={{ px: 1.5, py: 2, flexGrow: 1 }}>
        {navItems.map((item) => {
          const selected = location.pathname === item.path;
          return (
            <ListItemButton
              key={item.path}
              component={RouterLink}
              to={item.path}
              selected={selected}
              onClick={() => setMobileOpen(false)}
              sx={{
                borderRadius: 2.5,
                mb: 0.5,
                minHeight: 44,
                transition: 'background-color 140ms ease',
                '&.Mui-selected': {
                  bgcolor: 'action.selected',
                  fontWeight: 600,
                },
              }}
            >
              <ListItemIcon sx={{ minWidth: 40, color: selected ? 'primary.main' : 'text.secondary' }}>
                {item.icon}
              </ListItemIcon>
              <ListItemText primary={t(item.labelKey)} />
            </ListItemButton>
          );
        })}
      </List>
    </Box>
  );

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh', bgcolor: 'background.default' }}>
      {/* Mobile temporary drawer */}
      <Drawer
        variant="temporary"
        open={mobileOpen}
        onClose={() => setMobileOpen(false)}
        ModalProps={{ keepMounted: true }}
        sx={{
          display: { xs: 'block', md: 'none' },
          '& .MuiDrawer-paper': { width: DRAWER_WIDTH, boxSizing: 'border-box' },
        }}
      >
        {drawerContent}
      </Drawer>

      {/* Desktop permanent sidebar */}
      <Drawer
        variant="permanent"
        open
        sx={{
          display: { xs: 'none', md: 'block' },
          width: DRAWER_WIDTH,
          flexShrink: 0,
          '& .MuiDrawer-paper': { width: DRAWER_WIDTH, boxSizing: 'border-box' },
        }}
      >
        {drawerContent}
      </Drawer>

      {/* Main column */}
      <Box sx={{ flexGrow: 1, display: 'flex', flexDirection: 'column', minWidth: 0 }}>
        <AppBar position="sticky">
          <Toolbar sx={{ gap: 1 }}>
            <IconButton
              aria-label="Open navigation menu"
              onClick={() => setMobileOpen(true)}
              sx={{ display: { md: 'none' } }}
            >
              <MenuIcon />
            </IconButton>

            <Typography variant="h3" component="div" sx={{ flexGrow: 1 }} noWrap>
              {title}
            </Typography>

            <LanguageSwitcher />

            <Tooltip title={mode === 'light' ? t('common.switchToDark') : t('common.switchToLight')}>
              <IconButton aria-label="Toggle theme" onClick={toggleMode}>
                {mode === 'light' ? <DarkModeIcon /> : <LightModeIcon />}
              </IconButton>
            </Tooltip>

            {profile && (
              <>
                <IconButton
                  aria-label="Open user menu"
                  onClick={(e) => setMenuAnchor(e.currentTarget)}
                  sx={{ borderRadius: 2, px: 1, gap: 1 }}
                >
                  <Avatar sx={{ width: 32, height: 32, bgcolor: 'primary.main', color: 'primary.contrastText', fontSize: '0.875rem' }}>
                    {profile.name.charAt(0).toUpperCase()}
                  </Avatar>
                  <Box sx={{ display: { xs: 'none', sm: 'block' }, textAlign: 'start' }}>
                    <Typography variant="body2" sx={{ fontWeight: 600, lineHeight: 1.2 }}>
                      {profile.name}
                    </Typography>
                  </Box>
                </IconButton>

                <Menu
                  anchorEl={menuAnchor}
                  open={Boolean(menuAnchor)}
                  onClose={() => setMenuAnchor(null)}
                >
                  <Box sx={{ px: 2, py: 1 }}>
                    <Typography variant="body2" sx={{ fontWeight: 700 }}>
                      {profile.name}
                    </Typography>
                    {role && <Chip label={role} size="small" color="secondary" sx={{ mt: 0.5 }} />}
                  </Box>
                  <Divider />
                  <MenuItem onClick={handleLogout} sx={{ minHeight: 44, gap: 1 }}>
                    <LogoutIcon fontSize="small" />
                    {t('common.logout')}
                  </MenuItem>
                </Menu>
              </>
            )}
          </Toolbar>
        </AppBar>

        <Box component="main" sx={{ flexGrow: 1, p: { xs: 2, sm: 3, md: 4 }, maxWidth: 1280, width: '100%', mx: 'auto' }}>
          {children}
        </Box>
      </Box>
    </Box>
  );
}
