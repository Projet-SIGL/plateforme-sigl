import { describe, expect, it } from 'vitest';
import { activeNavigationPath, NAVIGATION_ITEMS, navigationItemsFor } from './navigation';

describe('navigationItemsFor', () => {
  it('keeps only the home page for a user without a platform role', () => {
    expect(navigationItemsFor([]).map((item) => item.path)).toEqual(['/']);
  });

  it('offers exactly one supervision entry to administrators and none to HR', () => {
    expect(navigationItemsFor(['ADMIN']).filter((item) => item.path === '/supervision')).toHaveLength(1);
    expect(navigationItemsFor(['HR']).map((item) => item.path)).not.toContain('/supervision');
  });

  it('never offers the projects to a school (R7)', () => {
    expect(navigationItemsFor(['SCHOOL']).map((item) => item.path)).not.toContain('/projets');
  });
});

describe('activeNavigationPath', () => {
  it.each([
    ['/', '/'],
    ['/projets', '/projets'],
    ['/projets/42/reunions', '/projets'],
    ['/apprentis/7/evaluations', '/apprentis'],
    ['/tableau-de-bord', '/tableau-de-bord'],
  ])('puts %s in the %s section', (pathname, expected) => {
    expect(activeNavigationPath(NAVIGATION_ITEMS, pathname)).toBe(expected);
  });

  it('selects no section for a page outside the tree', () => {
    expect(activeNavigationPath(NAVIGATION_ITEMS, '/inconnu')).toBe(false);
  });

  it('selects no section for a link the user cannot see', () => {
    expect(activeNavigationPath(navigationItemsFor(['SCHOOL']), '/projets/42')).toBe(false);
  });
});
