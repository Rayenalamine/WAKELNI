import { CssBaseline, ThemeProvider, createTheme } from '@mui/material';
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import { HomePage } from './pages/HomePage';

// Default Material UI theme for Wakelni.
const theme = createTheme({
  palette: {
    primary: {
      main: '#e65100',
    },
    secondary: {
      main: '#00695c',
    },
  },
});

/**
 * Root application component: provides MUI theme, CSS reset, and client-side routing.
 */
export default function App() {
  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<HomePage />} />
        </Routes>
      </BrowserRouter>
    </ThemeProvider>
  );
}
