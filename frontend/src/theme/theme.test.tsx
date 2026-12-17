import { render, screen } from '@testing-library/react';
import { Button, TextField, ThemeProvider } from '@mui/material';
import { describe, expect, it } from 'vitest';
import { lightPalette, theme } from './theme';

function renderWithTheme(ui: React.ReactElement) {
  return render(<ThemeProvider theme={theme}>{ui}</ThemeProvider>);
}

function hexToRgb(hex: string): string {
  const [red, green, blue] = [1, 3, 5].map((start) => parseInt(hex.slice(start, start + 2), 16));
  return `rgb(${red}, ${green}, ${blue})`;
}

// Only the light scheme is rendered here. The dark values go through the same token, and
// `npm run check:contrast` checks the ratios of both schemes.
describe('theme control borders (WCAG 1.4.11)', () => {
  it('draws the outlined input border with the controlBorder token', () => {
    const { container } = renderWithTheme(<TextField label="Nom" />);
    const outline = container.querySelector('fieldset');

    expect(outline).not.toBeNull();
    expect(getComputedStyle(outline as Element).borderColor).toBe(
      hexToRgb(lightPalette.controlBorder),
    );
  });

  it('draws the outlined button border in the full label colour', () => {
    renderWithTheme(<Button variant="outlined">Annuler</Button>);
    const button = screen.getByRole('button', { name: 'Annuler' });

    expect(getComputedStyle(button).borderColor).toBe(hexToRgb(lightPalette.primary.main));
    expect(getComputedStyle(button).borderColor).toBe(getComputedStyle(button).color);
  });
});
