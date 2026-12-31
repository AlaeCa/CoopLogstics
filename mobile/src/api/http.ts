import { config } from '../config';

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message);
  }
}

/** delivery-service répond {message}, order-coop-service répond un ProblemDetail {detail}. */
export function errorMessage(status: number, body: unknown, retryAfter?: string | null): string {
  if (status === 429) return `Trop de requêtes, réessayez dans ${retryAfter ?? '60'} s.`;
  const b = body as { message?: string; detail?: string } | null;
  if (b?.message ?? b?.detail) return (b.message ?? b.detail)!;
  if (status === 403) return 'Accès refusé.';
  return `Erreur du serveur (${status}).`;
}

export type TokenProvider = (forceRefresh?: boolean) => Promise<string>;

export function createHttp(getToken: TokenProvider) {
  return async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
    const isForm = body instanceof FormData;
    const send = async (token: string) => {
      try {
        return await fetch(config.apiUrl + path, {
          method,
          headers: {
            Authorization: `Bearer ${token}`,
            ...(body !== undefined && !isForm && { 'Content-Type': 'application/json' }),
          },
          body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
        });
      } catch {
        throw new ApiError(0, 'Serveur injoignable. Vérifiez votre connexion.');
      }
    };

    let response = await send(await getToken());
    if (response.status === 401) response = await send(await getToken(true));

    const data = await response.json().catch(() => null);
    if (!response.ok) {
      const retry = response.headers.get('Retry-After');
      throw new ApiError(response.status, errorMessage(response.status, data, retry));
    }
    return data as T;
  };
}
