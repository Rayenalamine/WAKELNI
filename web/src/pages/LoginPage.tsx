import { useState, type FormEvent } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  FormControlLabel,
  IconButton,
  InputAdornment,
  Link,
  Stack,
  Switch,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material';
import DarkModeIcon from '@mui/icons-material/DarkMode';
import LightModeIcon from '@mui/icons-material/LightMode';
import Visibility from '@mui/icons-material/Visibility';
import VisibilityOff from '@mui/icons-material/VisibilityOff';
import { useTranslation } from 'react-i18next';
import { Navigate } from 'react-router-dom';
import { BrandLogo } from '../components/BrandLogo';
import { LanguageSwitcher } from '../components/LanguageSwitcher';
import { getHomePathForRole } from '../components/RouteGuards';
import { useAuth } from '../contexts/AuthContext';
import { useThemeMode } from '../contexts/ThemeModeContext';
import { isQaEmulatorMode, setQaEmulatorMode } from '../config/firebase';

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/**
 * Polished single login page for SUPER_ADMIN and RESTAURANT_ADMIN.
 * Supports EN / FR / AR (RTL), light / dark themes, and password reset (FR-05).
 */
export function LoginPage() {
  const { t } = useTranslation();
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
      setFormError(t('login.invalidEmail'));
      return;
    }

    if (!password) {
      setFormError(t('login.enterPassword'));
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
      setResetError(t('login.invalidEmail'));
      return;
    }

    setResetSending(true);
    try {
      await resetPassword(resetEmail);
      setResetMessage(t('login.resetSent'));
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
            {t('login.heroTitle')}
          </Typography>
          <Typography variant="body1" sx={{ opacity: 0.92 }}>
            {t('login.heroSubtitle')}
          </Typography>
        </Box>
        <Typography variant="caption" sx={{ opacity: 0.85 }}>
          {t('login.heroFooter')}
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
        <Stack
          direction="row"
          spacing={1}
          sx={{ position: 'absolute', top: 16, insetInlineEnd: 16, alignItems: 'center' }}
        >
          <LanguageSwitcher />
          <Tooltip title={mode === 'light' ? t('common.switchToDark') : t('common.switchToLight')}>
            <IconButton aria-label="Toggle theme" onClick={toggleMode}>
              {mode === 'light' ? <DarkModeIcon /> : <LightModeIcon />}
            </IconButton>
          </Tooltip>
        </Stack>

        <Card sx={{ width: '100%', maxWidth: 420 }}>
          <CardContent sx={{ p: { xs: 3, sm: 4 } }}>
            <Stack spacing={1} sx={{ alignItems: 'center', mb: 3 }}>
              <BrandLogo />
              <Typography variant="body2" sx={{ color: 'text.secondary' }}>
                {t('login.subtitle')}
              </Typography>
              <Chip
                size="small"
                color={isQaEmulatorMode() ? 'warning' : 'success'}
                variant="outlined"
                label={isQaEmulatorMode() ? 'QA Emulator Mode (Localhost 9099/8090)' : 'Production Firebase (wakelni-c6fbd)'}
              />
            </Stack>

            {displayError && (
              <Alert severity="error" sx={{ mb: 2 }}>
                {displayError}
              </Alert>
            )}

            <Box component="form" onSubmit={handleSubmit} noValidate>
              <TextField
                label={t('login.email')}
                type="email"
                fullWidth
                required
                margin="normal"
                autoComplete="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />

              <TextField
                label={t('login.password')}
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
                  {t('login.forgotPassword')}
                </Link>
              </Box>

              <Button
                type="submit"
                variant="contained"
                fullWidth
                size="large"
                disabled={submitting || loading}
              >
                {submitting ? t('login.signingIn') : t('login.signIn')}
              </Button>

              <Box sx={{ mt: 2, pt: 1.5, borderTop: 1, borderColor: 'divider', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <FormControlLabel
                  control={
                    <Switch
                      size="small"
                      checked={isQaEmulatorMode()}
                      onChange={(e) => setQaEmulatorMode(e.target.checked)}
                    />
                  }
                  label={<Typography variant="caption" color="text.secondary">QA Emulator</Typography>}
                />
                <Typography variant="caption" color="text.secondary">
                  {isQaEmulatorMode() ? 'QA accounts enabled' : 'Live accounts only'}
                </Typography>
              </Box>

              <Box sx={{ textAlign: 'center', mt: 2, display: 'flex', justifyContent: 'center', gap: 2, flexWrap: 'wrap' }}>
                <Link href="/explore" variant="body2" sx={{ fontWeight: 600 }}>
                  Explore Djerba Marketplace (QA Preview)
                </Link>
                <Link href="/apply" variant="body2">
                  Become a Wakelni Partner
                </Link>
              </Box>
            </Box>
          </CardContent>
        </Card>
      </Box>

      <Dialog open={resetOpen} onClose={() => setResetOpen(false)} fullWidth maxWidth="xs">
        <DialogTitle>{t('login.resetTitle')}</DialogTitle>
        <DialogContent>
          <Typography variant="body2" sx={{ color: 'text.secondary', mb: 2 }}>
            {t('login.resetDescription')}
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
            label={t('login.email')}
            type="email"
            fullWidth
            autoFocus
            value={resetEmail}
            onChange={(e) => setResetEmail(e.target.value)}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setResetOpen(false)}>{t('common.close')}</Button>
          <Button variant="contained" onClick={handleSendReset} disabled={resetSending}>
            {resetSending ? t('login.sending') : t('login.sendResetLink')}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
