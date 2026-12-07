import { describe, expect, it } from 'vitest';
import { ApiError } from './apiClient';
import { createQueryClient, shouldRetry } from './queryClient';

describe('shouldRetry', () => {
  it('never retries client errors such as an expired session or a denied access', () => {
    expect(shouldRetry(0, new ApiError(401, 'unauthorized'))).toBe(false);
    expect(shouldRetry(0, new ApiError(403, 'forbidden'))).toBe(false);
  });

  it('retries server errors and network failures up to three times', () => {
    expect(shouldRetry(0, new ApiError(503, 'unavailable'))).toBe(true);
    expect(shouldRetry(2, new TypeError('Failed to fetch'))).toBe(true);
    expect(shouldRetry(3, new ApiError(503, 'unavailable'))).toBe(false);
  });

  it('is the default retry policy of the query client', () => {
    expect(createQueryClient().getDefaultOptions().queries?.retry).toBe(shouldRetry);
  });
});
