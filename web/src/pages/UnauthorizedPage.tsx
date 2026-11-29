import { Box, Button, Card, CardContent, Container, Stack, Typography } from '@mui/material';
import { useTranslation } from 'react-i18next';
import { Link as RouterLink } from 'react-router-dom';
import { BrandLogo } from '../components/BrandLogo';
import { getHomePathForRole } from '../components/RouteGuards';
import { useAuth } from '../contexts/AuthContext';

/**
 * 403 Unauthorized page shown when a signed-in user visits a route outside their role.
 */
export function UnauthorizedPage() {
  const { t } = useTranslation();
  const { role } = useAuth();

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default', display: 'flex', alignItems: 'center' }}>
      <Container maxWidth="sm">
        <Card>
          <CardContent sx={{ p: 4, textAlign: 'center' }}>
            <Stack spacing={2} sx={{ alignItems: 'center' }}>
              <BrandLogo />
              <Typography variant="h1" sx={{ color: 'error.main' }}>
                {t('errors.unauthorizedTitle')}
              </Typography>
              <Typography variant="body1" sx={{ color: 'text.secondary' }}>
                {t('errors.unauthorizedDesc')}
              </Typography>
              <Button component={RouterLink} to={getHomePathForRole(role)} variant="contained">
                {t('errors.goToDashboard')}
              </Button>
            </Stack>
          </CardContent>
        </Card>
      </Container>
    </Box>
  );
}
