import { Box, Button, Container, Paper, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { getHomePathForRole } from '../components/RouteGuards';
import { useAuth } from '../contexts/AuthContext';

/**
 * 403 Unauthorized page shown when a signed-in user visits a route for another role.
 */
export function UnauthorizedPage() {
  const { role } = useAuth();

  return (
    <Container maxWidth="sm">
      <Box sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <Paper elevation={3} sx={{ p: 4, textAlign: 'center', width: '100%' }}>
          <Typography variant="h3" color="error" gutterBottom>
            403
          </Typography>
          <Typography variant="h5" gutterBottom>
            Unauthorized
          </Typography>
          <Typography variant="body1" color="text.secondary" sx={{ mb: 3 }}>
            You do not have permission to access this area.
          </Typography>
          <Button component={RouterLink} to={getHomePathForRole(role)} variant="contained">
            Go to My Dashboard
          </Button>
        </Paper>
      </Box>
    </Container>
  );
}

