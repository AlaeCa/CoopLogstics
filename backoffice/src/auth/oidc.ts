// Connexion Keycloak : Authorization Code + PKCE (S256), client public sans secret.
// Les jetons restent en sessionStorage (effacés à la fermeture de l'onglet), jamais en localStorage.

const REALM = 'cooplogistics';
const CLIENT_ID = import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'cooplogistics-frontend';
const SESSION_KEY = 'coop_oidc_session';
const FLOW_KEY = 'coop_oidc_flow';

export interface OidcSession {
  accessToken: string;
  refreshToken?: string;
  idToken?: string;
  expiresAt: number; // epoch ms
}

export interface UserProfile {
  subject: string;
  username: string;
  name: string;
  email?: string;
  roles: string[];
}

/** Base Keycloak : même origine que le backoffice en production (CloudFront relaie /realms vers Keycloak). */
export function keycloakBaseUrl(): string {
  const configured = import.meta.env.VITE_KEYCLOAK_URL as string | undefined;
  return (configured || window.location.origin).replace(/\/+$/, '');
}

function realmUrl(): string {
  return `${keycloakBaseUrl()}/realms/${REALM}/protocol/openid-connect`;
}

function redirectUri(): string {
  return `${window.location.origin}/`;
}

function base64Url(bytes: ArrayBuffer | Uint8Array): string {
  const arr = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  let s = '';
  arr.forEach((b) => (s += String.fromCharCode(b)));
  return btoa(s).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function randomString(size = 32): string {
  return base64Url(crypto.getRandomValues(new Uint8Array(size)));
}

async function challengeFor(verifier: string): Promise<string> {
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier));
  return base64Url(digest);
}

export function decodeJwt(token: string): Record<string, unknown> {
  const part = token.split('.')[1] ?? '';
  const padded = part.replace(/-/g, '+').replace(/_/g, '/') + '='.repeat((4 - (part.length % 4)) % 4);
  const json = decodeURIComponent(
    atob(padded)
      .split('')
      .map((c) => '%' + c.charCodeAt(0).toString(16).padStart(2, '0'))
      .join('')
  );
  return JSON.parse(json) as Record<string, unknown>;
}

export function profileFrom(session: OidcSession): UserProfile {
  const claims = decodeJwt(session.accessToken);
  const realmAccess = claims.realm_access as { roles?: string[] } | undefined;
  const username = (claims.preferred_username as string) || (claims.sub as string) || 'utilisateur';
  return {
    subject: (claims.sub as string) || '',
    username,
    name: (claims.name as string) || username,
    email: claims.email as string | undefined,
    roles: realmAccess?.roles ?? [],
  };
}

export function loadSession(): OidcSession | null {
  const raw = sessionStorage.getItem(SESSION_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as OidcSession;
  } catch {
    sessionStorage.removeItem(SESSION_KEY);
    return null;
  }
}

function saveSession(tokens: Record<string, unknown>): OidcSession {
  const session: OidcSession = {
    accessToken: tokens.access_token as string,
    refreshToken: tokens.refresh_token as string | undefined,
    idToken: tokens.id_token as string | undefined,
    expiresAt: Date.now() + Number(tokens.expires_in ?? 300) * 1000,
  };
  sessionStorage.setItem(SESSION_KEY, JSON.stringify(session));
  return session;
}

export function clearSession(): void {
  sessionStorage.removeItem(SESSION_KEY);
}

/** Redirige vers la page de connexion Keycloak. */
export async function login(returnTo = window.location.pathname): Promise<void> {
  const verifier = randomString(48);
  const state = randomString(16);
  sessionStorage.setItem(FLOW_KEY, JSON.stringify({ verifier, state, returnTo }));
  const params = new URLSearchParams({
    client_id: CLIENT_ID,
    redirect_uri: redirectUri(),
    response_type: 'code',
    scope: 'openid',
    state,
    code_challenge: await challengeFor(verifier),
    code_challenge_method: 'S256',
  });
  window.location.assign(`${realmUrl()}/auth?${params.toString()}`);
}

/**
 * Termine la connexion si l'URL contient ?code=&state= (retour de Keycloak).
 * Retourne le chemin à rouvrir, ou null si ce n'est pas un retour de connexion.
 */
export async function completeLoginIfNeeded(): Promise<{ session: OidcSession; returnTo: string } | null> {
  const url = new URL(window.location.href);
  const code = url.searchParams.get('code');
  const state = url.searchParams.get('state');
  const error = url.searchParams.get('error');
  if (!code && !error) return null;

  const flowRaw = sessionStorage.getItem(FLOW_KEY);
  sessionStorage.removeItem(FLOW_KEY);
  window.history.replaceState({}, document.title, url.pathname);

  if (error) throw new Error(url.searchParams.get('error_description') || error);
  const flow = flowRaw ? (JSON.parse(flowRaw) as { verifier: string; state: string; returnTo: string }) : null;
  if (!flow || flow.state !== state) throw new Error('Retour de connexion invalide (state). Reconnectez-vous.');

  const res = await fetch(`${realmUrl()}/token`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({
      grant_type: 'authorization_code',
      client_id: CLIENT_ID,
      code: code!,
      redirect_uri: redirectUri(),
      code_verifier: flow.verifier,
    }),
  });
  if (!res.ok) throw new Error(`Échec de l'échange du code (${res.status}).`);
  return { session: saveSession(await res.json()), returnTo: flow.returnTo || '/' };
}

/** Rafraîchit le jeton s'il expire dans moins de 30 s. Retourne null si la session est perdue. */
export async function freshSession(current: OidcSession | null): Promise<OidcSession | null> {
  if (!current) return null;
  if (current.expiresAt - Date.now() > 30_000) return current;
  if (!current.refreshToken) {
    clearSession();
    return null;
  }
  const res = await fetch(`${realmUrl()}/token`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({
      grant_type: 'refresh_token',
      client_id: CLIENT_ID,
      refresh_token: current.refreshToken,
    }),
  });
  if (!res.ok) {
    clearSession();
    return null;
  }
  return saveSession(await res.json());
}

export function logout(session: OidcSession | null): void {
  clearSession();
  const params = new URLSearchParams({ client_id: CLIENT_ID, post_logout_redirect_uri: redirectUri() });
  if (session?.idToken) params.set('id_token_hint', session.idToken);
  window.location.assign(`${realmUrl()}/logout?${params.toString()}`);
}
