import { Box, Button, Card, CardContent, Container, Stack, Typography } from '@mui/material';
import { useTranslation } from 'react-i18next';
import { Link as RouterLink } from 'react-router-dom';
import { BrandLogo } from '../components/BrandLogo';

/**
 * 404 Not Found page for unknown routes.
 */
export function NotFoundPage() {
  const { t } = useTranslation();

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default', display: 'flex', alignItems: 'center' }}>
      <Container maxWidth="sm">
        <Card>
          <CardContent sx={{ p: 4, textAlign: 'center' }}>
            <Stack spacing={2} sx={{ alignItems: 'center' }}>
              <BrandLogo />
              <Typography variant="h1">{t('errors.notFoundTitle')}</Typography>
              <Typography variant="body1" sx={{ color: 'text.secondary' }}>
                {t('errors.notFoundDesc')}
              </Typography>
              <Button component={RouterLink} to="/" variant="contained">
                {t('errors.backToHome')}
              </Button>
            </Stack>
          </CardContent>
        </Card>
      </Container>
    </Box>
  );
}
