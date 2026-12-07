import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, createApiClient } from './apiClient';

const BASE_URL = 'http://gateway.test/api';

function mockFetch(response: Response) {
  const fetchMock = vi.fn(async () => response);
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function sentHeaders(fetchMock: ReturnType<typeof mockFetch>): Headers {
  const [, init] = fetchMock.mock.calls[0] as unknown as [string, RequestInit];
  return new Headers(init.headers);
}

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('createApiClient', () => {
  it('calls the gateway with the access token and returns the JSON body', async () => {
    const fetchMock = mockFetch(Response.json([{ id: 1 }]));
    const request = createApiClient(BASE_URL, async () => 'token-1');

    await expect(request('/projets')).resolves.toEqual([{ id: 1 }]);

    expect(fetchMock).toHaveBeenCalledWith(`${BASE_URL}/projets`, expect.anything());
    expect(sentHeaders(fetchMock).get('Authorization')).toBe('Bearer token-1');
  });

  it('sends JSON bodies with a JSON content type', async () => {
    const fetchMock = mockFetch(new Response(null, { status: 204 }));
    const request = createApiClient(BASE_URL, async () => 'token-1');

    await expect(request('/projets', { method: 'POST', body: '{}' })).resolves.toBeUndefined();

    expect(sentHeaders(fetchMock).get('Content-Type')).toBe('application/json');
  });

  it('lets the browser set the content type of uploads', async () => {
    const fetchMock = mockFetch(new Response(null, { status: 204 }));
    const request = createApiClient(BASE_URL, async () => 'token-1');

    await request('/documents', { method: 'POST', body: new FormData() });

    expect(sentHeaders(fetchMock).has('Content-Type')).toBe(false);
  });

  it('throws an ApiError carrying the HTTP status', async () => {
    mockFetch(new Response(null, { status: 403 }));
    const request = createApiClient(BASE_URL, async () => 'token-1');

    const error = await request('/projets/42').catch((caught: unknown) => caught);

    expect(error).toBeInstanceOf(ApiError);
    expect((error as ApiError).status).toBe(403);
  });

  it('does not call the gateway without a token', async () => {
    const fetchMock = mockFetch(Response.json({}));
    const request = createApiClient(BASE_URL, async () => {
      throw new Error('not authenticated');
    });

    await expect(request('/projets')).rejects.toThrow('not authenticated');
    expect(fetchMock).not.toHaveBeenCalled();
  });
});
