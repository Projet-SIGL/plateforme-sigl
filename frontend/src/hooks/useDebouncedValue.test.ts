import { act, renderHook } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { useDebouncedValue } from './useDebouncedValue';

describe('useDebouncedValue', () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  it('keeps the previous value until the new one has been stable for the delay', () => {
    const { result, rerender } = renderHook(({ value }) => useDebouncedValue(value, 300), {
      initialProps: { value: 'e' },
    });
    rerender({ value: 'es' });
    act(() => vi.advanceTimersByTime(200));
    rerender({ value: 'ese' });
    act(() => vi.advanceTimersByTime(200));
    expect(result.current).toBe('e');

    act(() => vi.advanceTimersByTime(100));
    expect(result.current).toBe('ese');
  });
});
