import { useEffect, useState, type FormEvent } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  IconButton,
  InputAdornment,
  List,
  ListItem,
  ListItemText,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import Visibility from '@mui/icons-material/Visibility';
import VisibilityOff from '@mui/icons-material/VisibilityOff';
import {
  createRestaurantAdminAccount,
  subscribeToRestaurantAdmins,
} from '../services/adminUserService';
import type { Restaurant, UserProfile } from '../types/models';

interface RestaurantAdminsDialogProps {
  restaurant: Restaurant | null;
  onClose: () => void;
}

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function checkPasswordStrength(password: string): string | null {
  if (password.length < 8) return 'Password must be at least 8 characters.';
  if (!/[A-Z]/.test(password)) return 'Password must include at least one uppercase letter.';
  if (!/[a-z]/.test(password)) return 'Password must include at least one lowercase letter.';
  if (!/\d/.test(password)) return 'Password must include at least one number.';
  return null;
}

/**
 * Panel to list existing RESTAURANT_ADMIN users for a restaurant and create new ones
 * using a secondary Firebase app instance so the Super Admin stays signed in.
 */
export function RestaurantAdminsDialog({ restaurant, onClose }: RestaurantAdminsDialogProps) {
  const [admins, setAdmins] = useState<UserProfile[]>([]);
  const [loading, setLoading] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  const [formError, setFormError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!restaurant?.id) return;
    setLoading(true);
    setLoadError(null);
    setFormError(null);
    setSuccessMsg(null);

    const unsubscribe = subscribeToRestaurantAdmins(
      restaurant.id,
      (list) => {
        setAdmins(list);
        setLoading(false);
      },
      (err) => {
        setLoadError(err.message);
        setLoading(false);
      },
    );

    return () => unsubscribe();
  }, [restaurant?.id]);

  const handleCreate = async (event: FormEvent) => {
    event.preventDefault();
    if (!restaurant?.id) return;

    setFormError(null);
    setSuccessMsg(null);

    if (!name.trim()) {
      setFormError('Admin name is required.');
      return;
    }
    if (!EMAIL_REGEX.test(email.trim())) {
      setFormError('Please enter a valid email address.');
      return;
    }
    if (!phone.trim()) {
      setFormError('Phone number is required.');
      return;
    }
    const pwdError = checkPasswordStrength(password);
    if (pwdError) {
      setFormError(pwdError);
      return;
    }

    setSubmitting(true);
    try {
      await createRestaurantAdminAccount({
        restaurantId: restaurant.id,
        name,
        email,
        phone,
        password,
      });
      setSuccessMsg(`Created restaurant admin account for ${email.trim()}.`);
      setName('');
      setEmail('');
      setPhone('');
      setPassword('');
    } catch (err) {
      setFormError(err instanceof Error ? err.message : 'Failed to create admin account.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Dialog open={Boolean(restaurant)} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle>Restaurant Admins — {restaurant?.name}</DialogTitle>
      <DialogContent>
        <Typography variant="subtitle2" gutterBottom>
          Existing Admins
        </Typography>

        {loadError && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {loadError}
          </Alert>
        )}

        {loading ? (
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            Loading admins...
          </Typography>
        ) : admins.length === 0 ? (
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            No restaurant admins assigned yet.
          </Typography>
        ) : (
          <List dense sx={{ mb: 2 }}>
            {admins.map((admin) => (
              <ListItem
                key={admin.id}
                secondaryAction={
                  <Chip
                    label={admin.suspended ? 'Suspended' : 'Active'}
                    color={admin.suspended ? 'error' : 'success'}
                    size="small"
                  />
                }
              >
                <ListItemText
                  primary={admin.name}
                  secondary={`${admin.email} • ${admin.phone || 'No phone'}`}
                />
              </ListItem>
            ))}
          </List>
        )}

        <Divider sx={{ my: 2 }} />

        <Typography variant="subtitle2" gutterBottom>
          Create New Restaurant Admin
        </Typography>

        {formError && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {formError}
          </Alert>
        )}
        {successMsg && (
          <Alert severity="success" sx={{ mb: 2 }}>
            {successMsg}
          </Alert>
        )}

        <Box component="form" onSubmit={handleCreate} noValidate>
          <Stack spacing={2}>
            <TextField
              label="Full Name"
              required
              fullWidth
              size="small"
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
            <TextField
              label="Email"
              type="email"
              required
              fullWidth
              size="small"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
            <TextField
              label="Phone"
              required
              fullWidth
              size="small"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
            />
            <TextField
              label="Temporary Password"
              type={showPassword ? 'text' : 'password'}
              required
              fullWidth
              size="small"
              helperText="At least 8 chars, with uppercase, lowercase, and a number."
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
            <Button type="submit" variant="contained" disabled={submitting}>
              {submitting ? 'Creating Admin...' : 'Create Admin Account'}
            </Button>
          </Stack>
        </Box>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Close</Button>
      </DialogActions>
    </Dialog>
  );
}

