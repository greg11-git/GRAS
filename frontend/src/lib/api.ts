export class ApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

export type ApiOptions = {
  method?: string;
  token?: string | null;
  roomId?: number | null;
  body?: unknown;
  signal?: AbortSignal;
};

const configuredApiRoot = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '');
const apiRoot = window.location.hostname === 'gras-gestion.netlify.app' ? '/api' : configuredApiRoot;

export async function waitForApiReady(signal?: AbortSignal): Promise<void> {
  const deadline = Date.now() + 240_000;
  while (Date.now() < deadline) {
    if (signal?.aborted) throw new DOMException('Annulé', 'AbortError');
    const controller = new AbortController();
    const abort = () => controller.abort();
    signal?.addEventListener('abort', abort, { once: true });
    const timeout = setTimeout(abort, 30_000);
    try {
      const response = await fetch(`${apiRoot}/health?check=${Date.now()}`, {
        cache: 'no-store', signal: controller.signal,
      });
      if (response.ok && (await response.json()).status === 'ok') return;
    } catch {
      if (signal?.aborted) throw new DOMException('Annulé', 'AbortError');
    } finally {
      clearTimeout(timeout);
      signal?.removeEventListener('abort', abort);
    }
    await new Promise<void>((resolve, reject) => {
      const timer = setTimeout(() => { signal?.removeEventListener('abort', cancelled); resolve(); }, 5_000);
      const cancelled = () => { clearTimeout(timer); reject(new DOMException('Annulé', 'AbortError')); };
      signal?.addEventListener('abort', cancelled, { once: true });
    });
  }
  throw new ApiError('Le serveur GRAS reste indisponible après plusieurs minutes. Réessayez plus tard.', 503);
}

export async function apiRequest<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const headers = new Headers({ Accept: 'application/json' });
  if (options.body !== undefined) headers.set('Content-Type', 'application/json');
  if (options.token) headers.set('Authorization', `Bearer ${options.token}`);
  if (options.roomId != null) headers.set('X-GRAS-Room-ID', String(options.roomId));

  let response: Response;
  try {
    response = await fetch(`${apiRoot}${path.startsWith('/') ? path : `/${path}`}`, {
      method: options.method || 'GET',
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
      signal: options.signal,
      credentials: 'same-origin',
    });
  } catch {
    throw new ApiError('Impossible de joindre GRAS. Vérifiez que le backend est démarré.', 0);
  }

  if (response.status === 204) return undefined as T;
  const raw = await response.text();
  let result: unknown;
  try {
    result = raw ? JSON.parse(raw) : undefined;
  } catch {
    result = raw;
  }
  if (!response.ok) {
    const body = result as { message?: string; error?: string } | undefined;
    const message = body?.message || (response.status === 403 && typeof result === 'string' && result.trim() === 'Invalid CORS request'
      ? 'Cette adresse locale est refusée par le serveur. Ouvrez http://127.0.0.1:5174 pour vous connecter.'
      : response.status === 502 || response.status === 503 || response.status === 504
      ? 'Le backend GRAS ne répond pas. Démarrez le backend et vérifiez sa connexion à MySQL.'
      : response.status === 401
      ? 'Votre session a expiré. Connectez-vous à nouveau.'
      : response.status === 403
        ? 'Accès refusé pour cette opération.'
        : `La requête a échoué (${response.status}).`);
    throw new ApiError(message, response.status);
  }
  return result as T;
}
