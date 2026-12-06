/// <reference types="vitest/config" />
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    // Keycloak redirect URIs and the gateway CORS origin are registered for this exact port,
    // so fail fast instead of silently moving to the next free port.
    port: 5173,
    strictPort: true,
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    coverage: {
      provider: 'v8',
      // lcov feeds SonarQube (coverage/lcov.info); text gives a summary in the terminal.
      reporter: ['text', 'lcov'],
      include: ['src/**/*.{ts,tsx}'],
      // Exclusions listed in the specification document (Part 4, Sonar coverage exclusions).
      exclude: ['src/**/*.d.ts', 'src/main.tsx', 'src/api/generated/**'],
    },
  },
});
