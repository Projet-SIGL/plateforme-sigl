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

  it('returns undefined for a success without a body, e.g. a 200 to a PATCH', async () => {
    mockFetch(new Response('', { status: 200 }));
    const request = createApiClient(BASE_URL, async () => 'token-1');

    await expect(request('/projets/12', { method: 'PATCH', body: '{}' })).resolves.toBeUndefined();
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

  it('keeps the ProblemDetail body so that the interface can show its message', async () => {
    const problem = { status: 409, detail: 'Taux total supérieur à 100 %', totalRate: 120 };
    mockFetch(Response.json(problem, { status: 409, headers: { 'Content-Type': 'application/problem+json' } }));
    const request = createApiClient(BASE_URL, async () => 'token-1');

    const error = await request('/projets/12/affectations', { method: 'POST', body: '{}' }).catch(
      (caught: unknown) => caught,
    );

    expect((error as ApiError).body).toEqual(problem);
  });

  it('keeps a non-JSON error body as text and an empty one as undefined', async () => {
    const request = createApiClient(BASE_URL, async () => 'token-1');

    mockFetch(new Response('Bad Gateway', { status: 502 }));
    const textError = await request('/projets').catch((caught: unknown) => caught);
    mockFetch(new Response(null, { status: 404 }));
    const emptyError = await request('/projets/99').catch((caught: unknown) => caught);

    expect((textError as ApiError).body).toBe('Bad Gateway');
    expect((emptyError as ApiError).body).toBeUndefined();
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
