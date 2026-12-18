/// <reference types="vitest/config" />
import { defineConfig } from 'vite';
import { configDefaults } from 'vitest/config';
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
    // Playwright specs live in e2e/ and run with their own runner, not with Vitest.
    exclude: [...configDefaults.exclude, 'e2e/**'],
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
