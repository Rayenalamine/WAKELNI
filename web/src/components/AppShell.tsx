import { AppBar, Box, Button, Chip, Container, Toolbar, Typography } from '@mui/material';
import LogoutIcon from '@mui/icons-material/Logout';
import type { ReactNode } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';

interface AppShellProps {
  title: string;
  children: ReactNode;
}

/**
 * Shared layout shell for authenticated portal pages (/admin and /restaurant).
 * Displays the Wakelni header, current user's name and role, and a Logout button.
 */
export function AppShell({ title, children }: AppShellProps) {
  const { profile, role, signOut } = useAuth();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await signOut();
    navigate('/login', { replace: true });
  };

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

          <Button
            color="inherit"
            startIcon={<LogoutIcon />}
            onClick={handleLogout}
          >
            Logout
          </Button>
        </Toolbar>
      </AppBar>

      <Container maxWidth="lg" sx={{ py: 4 }}>
        {children}
      </Container>
    </Box>
  );
}
