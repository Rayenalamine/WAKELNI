import { useState, type FormEvent } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  IconButton,
  InputAdornment,
  Link,
  Stack,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import DarkModeIcon from '@mui/icons-material/DarkMode';
import LightModeIcon from '@mui/icons-material/LightMode';
import Visibility from '@mui/icons-material/Visibility';
import VisibilityOff from '@mui/icons-material/VisibilityOff';
import { Navigate } from 'react-router-dom';
import { BrandLogo } from '../components/BrandLogo';
import { getHomePathForRole } from '../components/RouteGuards';
import { useAuth } from '../contexts/AuthContext';
import { useThemeMode } from '../contexts/ThemeModeContext';

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/**
 * Polished single login page for SUPER_ADMIN and RESTAURANT_ADMIN.
 * Desktop: split hero + sign-in card. Mobile: single column.
 */
export function LoginPage() {
  const { user, role, loading, authError, clearAuthError, signIn, resetPassword } = useAuth();
  const { mode, toggleMode } = useThemeMode();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const [resetOpen, setResetOpen] = useState(false);
  const [resetEmail, setResetEmail] = useState('');
  const [resetMessage, setResetMessage] = useState<string | null>(null);
  const [resetError, setResetError] = useState<string | null>(null);
  const [resetSending, setResetSending] = useState(false);

  if (!loading && user && (role === 'SUPER_ADMIN' || role === 'RESTAURANT_ADMIN')) {
    return <Navigate to={getHomePathForRole(role)} replace />;
  }

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setFormError(null);
    clearAuthError();

    if (!email.trim() || !EMAIL_REGEX.test(email.trim())) {
      setFormError('Please enter a valid email address.');
      return;
    }

    if (!password) {
      setFormError('Please enter your password.');
      return;
    }

    setSubmitting(true);
    try {
      await signIn(email, password);
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Sign-in failed.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleOpenReset = () => {
    setResetEmail(email.trim());
    setResetMessage(null);
    setResetError(null);
    setResetOpen(true);
  };

  const handleSendReset = async () => {
    setResetMessage(null);
    setResetError(null);

    if (!resetEmail.trim() || !EMAIL_REGEX.test(resetEmail.trim())) {
      setResetError('Please enter a valid email address.');
      return;
    }

    setResetSending(true);
    try {
      await resetPassword(resetEmail);
      setResetMessage('Password reset email sent. Please check your inbox.');
    } catch (err) {
      setResetError(err instanceof Error ? err.message : 'Could not send reset email.');
    } finally {
      setResetSending(false);
    }
  };

  const displayError = formError || authError;

  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'grid',
        gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' },
        bgcolor: 'background.default',
      }}
    >
      {/* Hero panel (desktop) */}
      <Box
        sx={{
          display: { xs: 'none', md: 'flex' },
          flexDirection: 'column',
          justifyContent: 'space-between',
          p: 6,
          background: (theme) =>
            `linear-gradient(145deg, ${theme.palette.primary.main} 0%, ${theme.palette.secondary.main} 100%)`,
          color: 'primary.contrastText',
        }}
      >
        <Typography variant="h2" sx={{ fontWeight: 800 }}>
          Wakelni • وكلني
        </Typography>
        <Box sx={{ maxWidth: 440 }}>
          <Typography variant="h1" gutterBottom>
            Djerba&apos;s local food delivery platform.
          </Typography>
          <Typography variant="body1" sx={{ opacity: 0.92 }}>
            Manage restaurants, live orders, menus, and delivery operations across the island from one unified portal.
          </Typography>
        </Box>
        <Typography variant="caption" sx={{ opacity: 0.85 }}>
          Djerba, Tunisia • Web Operations Portal
        </Typography>
      </Box>

      {/* Sign-in panel */}
      <Box
        sx={{
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'center',
          alignItems: 'center',
          p: { xs: 2, sm: 4 },
          position: 'relative',
        }}
      >
        <Box sx={{ position: 'absolute', top: 16, insetInlineEnd: 16 }}>
          <Tooltip title={mode === 'light' ? 'Switch to dark mode' : 'Switch to light mode'}>
            <IconButton aria-label="Toggle theme" onClick={toggleMode}>
              {mode === 'light' ? <DarkModeIcon /> : <LightModeIcon />}
            </IconButton>
          </Tooltip>
        </Box>

        <Card sx={{ width: '100%', maxWidth: 420 }}>
          <CardContent sx={{ p: { xs: 3, sm: 4 } }}>
            <Stack spacing={1} sx={{ alignItems: 'center', mb: 3 }}>
              <BrandLogo />
              <Typography variant="body2" sx={{ color: 'text.secondary' }}>
                Admin & Restaurant Portal — Sign In
              </Typography>
            </Stack>

            {displayError && (
              <Alert severity="error" sx={{ mb: 2 }}>
                {displayError}
              </Alert>
            )}

            <Box component="form" onSubmit={handleSubmit} noValidate>
              <TextField
                label="Email"
                type="email"
                fullWidth
                required
                margin="normal"
                autoComplete="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />

              <TextField
                label="Password"
                type={showPassword ? 'text' : 'password'}
                fullWidth
                required
                margin="normal"
                autoComplete="current-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                slotProps={{
                  input: {
                    endAdornment: (
                      <InputAdornment position="end">
                        <IconButton
                          aria-label={showPassword ? 'Hide password' : 'Show password'}
                          onClick={() => setShowPassword((prev) => !prev)}
                          edge="end"
                        >
                          {showPassword ? <VisibilityOff /> : <Visibility />}
                        </IconButton>
                      </InputAdornment>
                    ),
                  },
                }}
              />

              <Box sx={{ display: 'flex', justifyContent: 'flex-end', mt: 1, mb: 2 }}>
                <Link component="button" type="button" variant="body2" onClick={handleOpenReset}>
                  Forgot password?
                </Link>
              </Box>

              <Button
                type="submit"
                variant="contained"
                fullWidth
                size="large"
                disabled={submitting || loading}
              >
                {submitting ? 'Signing in...' : 'Sign In'}
              </Button>
            </Box>
          </CardContent>
        </Card>
      </Box>

      <Dialog open={resetOpen} onClose={() => setResetOpen(false)} fullWidth maxWidth="xs">
        <DialogTitle>Reset Password</DialogTitle>
        <DialogContent>
          <Typography variant="body2" sx={{ color: 'text.secondary', mb: 2 }}>
            Enter your account email and we will send you a password reset link.
          </Typography>
          {resetError && (
            <Alert severity="error" sx={{ mb: 2 }}>
              {resetError}
            </Alert>
          )}
          {resetMessage && (
            <Alert severity="success" sx={{ mb: 2 }}>
              {resetMessage}
            </Alert>
          )}
          <TextField
            label="Email"
            type="email"
            fullWidth
            autoFocus
            value={resetEmail}
            onChange={(e) => setResetEmail(e.target.value)}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setResetOpen(false)}>Close</Button>
          <Button variant="contained" onClick={handleSendReset} disabled={resetSending}>
            {resetSending ? 'Sending...' : 'Send Reset Link'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
