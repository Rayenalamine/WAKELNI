import { Box, Button, Card, CardContent, Container, Stack, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { BrandLogo } from '../components/BrandLogo';

/**
 * 404 Not Found page for unknown routes.
 */
export function NotFoundPage() {
  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default', display: 'flex', alignItems: 'center' }}>
      <Container maxWidth="sm">
        <Card>
          <CardContent sx={{ p: 4, textAlign: 'center' }}>
            <Stack spacing={2} sx={{ alignItems: 'center' }}>
              <BrandLogo />
              <Typography variant="h1">404 — Page Not Found</Typography>
              <Typography variant="body1" sx={{ color: 'text.secondary' }}>
                The page you are looking for does not exist.
              </Typography>
              <Button component={RouterLink} to="/" variant="contained">
                Back to Home
              </Button>
            </Stack>
          </CardContent>
        </Card>
      </Container>
    </Box>
  );
}
