export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

export type ApiRequest = <T>(path: string, init?: RequestInit) => Promise<T>;

/**
 * Builds the single entry point for HTTP calls: every request goes to the gateway and carries
 * the Keycloak access token. Hooks pass the returned function to TanStack Query.
 */
export function createApiClient(baseUrl: string, getAccessToken: () => Promise<string>): ApiRequest {
  return async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
    const headers = new Headers(init.headers);
    headers.set('Authorization', `Bearer ${await getAccessToken()}`);
    headers.set('Accept', 'application/json');
    // FormData bodies (document uploads) need the browser to set the multipart boundary itself.
    if (typeof init.body === 'string' && !headers.has('Content-Type')) {
      headers.set('Content-Type', 'application/json');
    }

    const response = await fetch(`${baseUrl}${path}`, { ...init, headers });
    if (!response.ok) {
      throw new ApiError(response.status, `${init.method ?? 'GET'} ${path} failed with status ${response.status}`);
    }
    if (response.status === 204) {
      return undefined as T;
    }
    return (await response.json()) as T;
  };
}
