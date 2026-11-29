import {
  AppBar,
  Box,
  Button,
  Chip,
  Container,
  Tab,
  Tabs,
  Toolbar,
  Typography,
} from '@mui/material';
import LogoutIcon from '@mui/icons-material/Logout';
import type { ReactNode } from 'react';
import { Link as RouterLink, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';

interface AppShellProps {
  title: string;
  children: ReactNode;
}

const ADMIN_NAV_ITEMS = [
  { label: 'Overview', path: '/admin' },
  { label: 'Restaurants', path: '/admin/restaurants' },
  { label: 'Delivery Fee', path: '/admin/settings' },
  { label: 'Couriers', path: '/admin/couriers' },
  { label: 'Orders', path: '/admin/orders' },
];

/**
 * Shared layout shell for authenticated portal pages (/admin and /restaurant).
 * Displays the Wakelni header, role navigation, current user's name/role, and Logout.
 */
export function AppShell({ title, children }: AppShellProps) {
  const { profile, role, signOut } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const handleLogout = async () => {
    await signOut();
    navigate('/login', { replace: true });
  };

  const currentAdminTab =
    ADMIN_NAV_ITEMS.find((item) => item.path === location.pathname)?.path ?? false;

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'grey.50' }}>
      <AppBar position="static">
        <Toolbar>
          <Typography variant="h6" component="div" sx={{ flexGrow: 1 }}>
            Wakelni — {title}
          </Typography>

          {profile && (
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, mr: 2 }}>
              <Typography variant="body2">{profile.name}</Typography>
              {role && (
                <Chip
                  label={role}
                  size="small"
                  color="secondary"
                  variant="filled"
                  sx={{ fontWeight: 600 }}
                />
              )}
            </Box>
          )}

          <Button color="inherit" startIcon={<LogoutIcon />} onClick={handleLogout}>
            Logout
          </Button>
        </Toolbar>

        {role === 'SUPER_ADMIN' && (
          <Box sx={{ bgcolor: 'background.paper', borderBottom: 1, borderColor: 'divider' }}>
            <Container maxWidth="lg">
              <Tabs
                value={currentAdminTab}
                variant="scrollable"
                scrollButtons="auto"
                textColor="primary"
                indicatorColor="primary"
              >
                {ADMIN_NAV_ITEMS.map((item) => (
                  <Tab
                    key={item.path}
                    label={item.label}
                    value={item.path}
                    component={RouterLink}
                    to={item.path}
                  />
                ))}
              </Tabs>
            </Container>
          </Box>
        )}
      </AppBar>

      <Container maxWidth="lg" sx={{ py: 4 }}>
        {children}
      </Container>
    </Box>
  );
}
