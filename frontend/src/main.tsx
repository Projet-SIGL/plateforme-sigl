import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
// MUI's default typography uses Roboto at these four weights but does not ship the font files.
import '@fontsource/roboto/300.css';
import '@fontsource/roboto/400.css';
import '@fontsource/roboto/500.css';
import '@fontsource/roboto/700.css';
import { CssBaseline, ThemeProvider } from '@mui/material';
import { BrowserRouter } from 'react-router';
import { App } from './App';
import { AppProviders } from './AppProviders';
import { createQueryClient } from './services/api/queryClient';
import { createKeycloakClient } from './services/auth/keycloakClient';
import { theme } from './theme/theme';

const rootElement = document.getElementById('root');
if (!rootElement) {
  throw new Error('Missing #root element in index.html');
}

// Created once, outside React, so that re-renders and StrictMode never create a second instance.
const keycloak = createKeycloakClient();
const queryClient = createQueryClient(() => {
  keycloak.login().catch((error: unknown) => console.error('Keycloak login redirect failed', error));
});

createRoot(rootElement).render(
  <StrictMode>
    <AppProviders keycloak={keycloak} queryClient={queryClient}>
      {/* defaultMode="system" follows the operating system's light or dark preference. */}
      <ThemeProvider theme={theme} defaultMode="system">
        <CssBaseline />
        <BrowserRouter>
          <App />
        </BrowserRouter>
      </ThemeProvider>
    </AppProviders>
  </StrictMode>,
);
