import { Box, Container, Paper, Typography } from '@mui/material';

/**
 * Temporary landing page for Stage 0 to verify Vite, React, MUI, and Router work.
 * Will be replaced by the Login page and role-based portals in Stage 1.
 */
export function HomePage() {
  return (
    <Container maxWidth="sm">
      <Box
        sx={{
          minHeight: '100vh',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
        }}
      >
        <Paper elevation={3} sx={{ p: 4, width: '100%', textAlign: 'center' }}>
          <Typography variant="h4" component="h1" gutterBottom>
            Wakelni Web Portal
          </Typography>
          <Typography variant="body1" color="text.secondary">
            Stage 0 project scaffold is running. Authentication and portals will be added in Stage 1.
          </Typography>
        </Paper>
      </Box>
    </Container>
  );
}

