import { useEffect, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Checkbox,
  Chip,
  Container,
  FormControlLabel,
  LinearProgress,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { createUserWithEmailAndPassword, signInWithEmailAndPassword } from 'firebase/auth';
import { doc, serverTimestamp, setDoc } from 'firebase/firestore';
import { auth, db } from '../config/firebase';
import { useAuth } from '../contexts/AuthContext';
import { BrandLogo } from '../components/BrandLogo';
import { InteractiveMap } from '../components/InteractiveMap';
import { defaultMapProvider } from '../services/mapProvider';
import {
  submitPartnerApplication,
  subscribeToOwnApplications,
} from '../services/partnerApplicationService';
import { uploadWakelniMedia } from '../services/storageService';
import type { GeoLocation, RestaurantApplication } from '../types/models';

const CUISINES = [
  'Tunisian Traditional',
  'Fast Food & Street Food',
  'Pizza & Sandwich',
  'Seafood & Mediterranean',
  'Homemade & Desserts',
];

export function PartnerApplyPage() {
  const { user } = useAuth();
  const [authEmail, setAuthEmail] = useState('');
  const [authPassword, setAuthPassword] = useState('');
  const [authMode, setAuthMode] = useState<'signup' | 'signin'>('signup');
  const [authBusy, setAuthBusy] = useState(false);

  const [restaurantName, setRestaurantName] = useState('');
  const [contactName, setContactName] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [address, setAddress] = useState('');
  const [cuisineCategory, setCuisineCategory] = useState(CUISINES[0]);
  const [location, setLocation] = useState<GeoLocation>({ lat: 33.8758, lng: 10.8575 });
  const [proposedCommissionRate, setProposedCommissionRate] = useState('15');
  const [termsAccepted, setTermsAccepted] = useState(false);
  const [logoUrl, setLogoUrl] = useState<string | undefined>();
  const [coverUrl, setCoverUrl] = useState<string | undefined>();
  const [businessDocUrl, setBusinessDocUrl] = useState<string | undefined>();
  const [uploadProgress, setUploadProgress] = useState<number | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [successId, setSuccessId] = useState<string | null>(null);
  const [ownApplications, setOwnApplications] = useState<RestaurantApplication[]>([]);

  useEffect(() => {
    if (!user?.uid) return;
    const unsub = subscribeToOwnApplications(
      user.uid,
      setOwnApplications,
      (err) => setError(err.message),
    );
    return () => unsub();
  }, [user?.uid]);

  const handlePartnerAuth = async () => {
    setError(null);
    setAuthBusy(true);
    try {
      if (authMode === 'signup') {
        const cred = await createUserWithEmailAndPassword(auth, authEmail.trim(), authPassword);
        await setDoc(doc(db, 'users', cred.user.uid), {
          name: contactName.trim() || authEmail.trim(),
          email: authEmail.trim(),
          phone: phone.trim(),
          role: 'CLIENT',
          suspended: false,
          language: 'en',
          createdAt: serverTimestamp(),
        });
      } else {
        await signInWithEmailAndPassword(auth, authEmail.trim(), authPassword);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Authentication failed.');
    } finally {
      setAuthBusy(false);
    }
  };

  const handleUpload = async (file: File, kind: 'logo' | 'cover' | 'document') => {
    if (!user?.uid) return;
    setError(null);
    setUploadProgress(0);
    try {
      const ext = file.name.split('.').pop() ?? 'jpg';
      const res = await uploadWakelniMedia({
        file,
        storagePath: `applications/${user.uid}/${kind}-${Date.now()}.${ext}`,
        ownerUid: user.uid,
        kind,
        onProgress: setUploadProgress,
      });
      if (kind === 'logo') setLogoUrl(res.downloadUrl);
      if (kind === 'cover') setCoverUrl(res.downloadUrl);
      if (kind === 'document') setBusinessDocUrl(res.downloadUrl);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Upload failed.');
    } finally {
      setUploadProgress(null);
    }
  };

  const handleMapSelect = async (loc: GeoLocation) => {
    setLocation(loc);
    if (defaultMapProvider.isRoutingConfigured()) {
      const rev = await defaultMapProvider.reverseGeocode(loc);
      if (rev) setAddress(rev);
    }
  };

  const handleSubmitApplication = async (asDraft: boolean) => {
    if (!user?.uid) return;
    setError(null);
    if (!restaurantName.trim() || !contactName.trim() || !phone.trim() || !address.trim()) {
      setError('Restaurant name, contact name, phone, and address are required.');
      return;
    }
    if (!asDraft && !termsAccepted) {
      setError('You must accept the Wakelni partner commercial terms before submitting.');
      return;
    }

    setSubmitting(true);
    try {
      const rate = Math.min(40, Math.max(0, Number(proposedCommissionRate) || 15)) / 100;
      const appId = await submitPartnerApplication({
        applicantUid: user.uid,
        restaurantName: restaurantName.trim(),
        contactName: contactName.trim(),
        phone: phone.trim(),
        email: email.trim() || user.email || '',
        address: address.trim(),
        location,
        cuisineCategory,
        logoUrl,
        coverUrl,
        businessDocUrl,
        termsAccepted,
        proposedCommissionRate: rate,
        status: asDraft ? 'DRAFT' : 'SUBMITTED',
      });
      setSuccessId(appId);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to submit application.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default', py: 5 }}>
      <Container maxWidth="md">
        <Stack spacing={3}>
          <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
            <BrandLogo />
            <Button component={RouterLink} to="/login" variant="outlined" size="small">
              Partner / Admin Sign In
            </Button>
          </Stack>

          <Box>
            <Typography variant="h1">Become a Wakelni Partner</Typography>
            <Typography variant="body1" color="text.secondary">
              Apply to list your restaurant on Wakelni in Djerba. Applications are reviewed and verified before activation.
            </Typography>
          </Box>

          {error && <Alert severity="error">{error}</Alert>}
          {successId && (
            <Alert severity="success">
              Application #{successId.slice(0, 8)} saved. You can track its review status below.
            </Alert>
          )}

          {!user ? (
            <Card variant="outlined">
              <CardContent>
                <Typography variant="h3" sx={{ mb: 2 }}>
                  Step 1 — Create or Sign In to Your Applicant Account
                </Typography>
                <Stack spacing={2}>
                  <TextField
                    label="Email"
                    type="email"
                    value={authEmail}
                    onChange={(e) => setAuthEmail(e.target.value)}
                    fullWidth
                  />
                  <TextField
                    label="Password"
                    type="password"
                    value={authPassword}
                    onChange={(e) => setAuthPassword(e.target.value)}
                    fullWidth
                  />
                  <Stack direction="row" spacing={2}>
                    <Button variant="contained" onClick={handlePartnerAuth} disabled={authBusy}>
                      {authMode === 'signup' ? 'Create Account & Continue' : 'Sign In & Continue'}
                    </Button>
                    <Button
                      variant="text"
                      onClick={() => setAuthMode(authMode === 'signup' ? 'signin' : 'signup')}
                    >
                      {authMode === 'signup'
                        ? 'Already have an account? Sign In'
                        : 'Need an account? Sign Up'}
                    </Button>
                  </Stack>
                </Stack>
              </CardContent>
            </Card>
          ) : (
            <>
              <Card variant="outlined">
                <CardContent>
                  <Stack spacing={2.5}>
                    <Typography variant="h3">Restaurant & Business Details</Typography>
                    <TextField
                      label="Restaurant Name"
                      value={restaurantName}
                      onChange={(e) => setRestaurantName(e.target.value)}
                      fullWidth
                      required
                    />
                    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                      <TextField
                        label="Owner / Contact Name"
                        value={contactName}
                        onChange={(e) => setContactName(e.target.value)}
                        fullWidth
                        required
                      />
                      <TextField
                        label="Business Phone"
                        value={phone}
                        onChange={(e) => setPhone(e.target.value)}
                        fullWidth
                        required
                      />
                    </Stack>
                    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                      <TextField
                        select
                        label="Cuisine Category"
                        value={cuisineCategory}
                        onChange={(e) => setCuisineCategory(e.target.value)}
                        fullWidth
                      >
                        {CUISINES.map((c) => (
                          <MenuItem key={c} value={c}>
                            {c}
                          </MenuItem>
                        ))}
                      </TextField>
                      <TextField
                        label="Proposed Commission (%) — configurable upon review"
                        type="number"
                        value={proposedCommissionRate}
                        onChange={(e) => setProposedCommissionRate(e.target.value)}
                        fullWidth
                      />
                    </Stack>

                    <TextField
                      label="Restaurant Street Address"
                      value={address}
                      onChange={(e) => setAddress(e.target.value)}
                      fullWidth
                      required
                    />

                    <Box>
                      <Typography variant="subtitle2" sx={{ mb: 1 }}>
                        Pin Restaurant Location on Map ({location.lat.toFixed(5)}, {location.lng.toFixed(5)})
                      </Typography>
                      <InteractiveMap
                        center={location}
                        marker={location}
                        interactiveSelect
                        onSelectLocation={handleMapSelect}
                        height={260}
                      />
                    </Box>

                    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
                      <Button variant="outlined" component="label">
                        Upload Logo {logoUrl ? '✓' : ''}
                        <input
                          hidden
                          type="file"
                          accept="image/jpeg,image/png,image/webp"
                          onChange={(e) => {
                            const f = e.target.files?.[0];
                            if (f) handleUpload(f, 'logo');
                          }}
                        />
                      </Button>
                      <Button variant="outlined" component="label">
                        Upload Cover Photo {coverUrl ? '✓' : ''}
                        <input
                          hidden
                          type="file"
                          accept="image/jpeg,image/png,image/webp"
                          onChange={(e) => {
                            const f = e.target.files?.[0];
                            if (f) handleUpload(f, 'cover');
                          }}
                        />
                      </Button>
                      <Button variant="outlined" component="label">
                        Upload Business Verification Doc {businessDocUrl ? '✓' : ''}
                        <input
                          hidden
                          type="file"
                          accept="image/jpeg,image/png,image/webp,application/pdf"
                          onChange={(e) => {
                            const f = e.target.files?.[0];
                            if (f) handleUpload(f, 'document');
                          }}
                        />
                      </Button>
                    </Stack>

                    {uploadProgress !== null && (
                      <LinearProgress variant="determinate" value={uploadProgress} />
                    )}

                    <FormControlLabel
                      control={
                        <Checkbox
                          checked={termsAccepted}
                          onChange={(e) => setTermsAccepted(e.target.checked)}
                        />
                      }
                      label="I confirm business ownership and accept Wakelni's partner terms and agreed commission structure."
                    />

                    <Stack direction="row" spacing={2}>
                      <Button
                        variant="outlined"
                        disabled={submitting}
                        onClick={() => handleSubmitApplication(true)}
                      >
                        Save Draft
                      </Button>
                      <Button
                        variant="contained"
                        disabled={submitting}
                        onClick={() => handleSubmitApplication(false)}
                      >
                        Submit Partner Application
                      </Button>
                    </Stack>
                  </Stack>
                </CardContent>
              </Card>

              {ownApplications.length > 0 && (
                <Card variant="outlined">
                  <CardContent>
                    <Typography variant="h3" sx={{ mb: 2 }}>
                      Your Applications
                    </Typography>
                    <Stack spacing={1.5}>
                      {ownApplications.map((appItem) => (
                        <Box
                          key={appItem.id}
                          sx={{
                            p: 2,
                            border: '1px solid',
                            borderColor: 'divider',
                            borderRadius: 1.5,
                            display: 'flex',
                            justifyContent: 'space-between',
                            alignItems: 'center',
                          }}
                        >
                          <Box>
                            <Typography fontWeight={700}>{appItem.restaurantName}</Typography>
                            <Typography variant="body2" color="text.secondary">
                              {appItem.address}
                            </Typography>
                            {appItem.reviewNotes && (
                              <Typography variant="caption" color="text.secondary">
                                Review note: {appItem.reviewNotes}
                              </Typography>
                            )}
                          </Box>
                          <Chip label={appItem.status} color="primary" variant="outlined" />
                        </Box>
                      ))}
                    </Stack>
                  </CardContent>
                </Card>
              )}
            </>
          )}
        </Stack>
      </Container>
    </Box>
  );
}

