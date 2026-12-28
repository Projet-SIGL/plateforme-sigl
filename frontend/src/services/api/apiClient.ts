export class ApiError extends Error {
  readonly status: number;
  /**
   * Parsed response body, usually a ProblemDetail (`detail`, plus extra fields such as the
   * existing school on a 409) that the UI shows to the user; raw text if it is not JSON,
   * undefined if the response has no body.
   */
  readonly body: unknown;

  constructor(status: number, message: string, body?: unknown) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.body = body;
  }
}

export type ApiRequest = <T>(path: string, init?: RequestInit) => Promise<T>;

async function readErrorBody(response: Response): Promise<unknown> {
  let text: string;
  try {
    text = await response.text();
  } catch {
    return undefined;
  }
  if (text === '') {
    return undefined;
  }
  try {
    return JSON.parse(text) as unknown;
  } catch {
    return text;
  }
}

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
      throw new ApiError(
        response.status,
        `${init.method ?? 'GET'} ${path} failed with status ${response.status}`,
        await readErrorBody(response),
      );
    }
    // 204, and some 200 or 201 answers (e.g. a PATCH), have no body.
    const text = await response.text();
    return (text === '' ? undefined : JSON.parse(text)) as T;
  };
}
