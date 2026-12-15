import { afterEach, describe, expect, it, vi } from 'vitest';
import {
  clearForcedLogin,
  LOGIN_LOOP_WINDOW_MS,
  recordForcedLogin,
  wasLoginForcedRecently,
} from './forcedLoginGuard';

afterEach(() => {
  window.sessionStorage.clear();
  vi.restoreAllMocks();
});

describe('forcedLoginGuard', () => {
  it('sees no recent forced login on a fresh tab', () => {
    expect(wasLoginForcedRecently()).toBe(false);
  });

  it('sees a forced login recorded within the window, and forgets it after', () => {
    recordForcedLogin(1_000_000);

    expect(wasLoginForcedRecently(1_000_000 + LOGIN_LOOP_WINDOW_MS - 1)).toBe(true);
    expect(wasLoginForcedRecently(1_000_000 + LOGIN_LOOP_WINDOW_MS)).toBe(false);
  });

  it('forgets a forced login once it is cleared', () => {
    recordForcedLogin(1_000_000);

    clearForcedLogin();

    expect(wasLoginForcedRecently(1_000_001)).toBe(false);
  });

  it('does not block the login when the browser refuses session storage', () => {
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new DOMException('denied', 'SecurityError');
    });
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('denied', 'SecurityError');
    });

    vi.spyOn(Storage.prototype, 'removeItem').mockImplementation(() => {
      throw new DOMException('denied', 'SecurityError');
    });

    expect(() => recordForcedLogin()).not.toThrow();
    expect(() => clearForcedLogin()).not.toThrow();
    expect(wasLoginForcedRecently()).toBe(false);
  });
});
