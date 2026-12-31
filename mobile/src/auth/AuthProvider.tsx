import {
  exchangeCodeAsync,
  makeRedirectUri,
  refreshAsync,
  useAuthRequest,
  useAutoDiscovery,
  type TokenResponse,
} from 'expo-auth-session';
import * as SecureStore from 'expo-secure-store';
import * as WebBrowser from 'expo-web-browser';
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from 'react';
import { createApi, type Api } from '../api';
import { createHttp } from '../api/http';
import { config } from '../config';
import { rolesFromToken } from '../domain/session';

WebBrowser.maybeCompleteAuthSession();

const KEY = 'cooplogistics.refreshToken';
const redirectUri = makeRedirectUri({ scheme: 'cooplogistics', path: 'auth' });

interface Auth {
  status: 'loading' | 'signedOut' | 'signedIn';
  roles: string[];
  error: string | null;
  canSignIn: boolean;
  signIn: () => void;
  signOut: () => Promise<void>;
  api: Api;
}

const AuthContext = createContext<Auth | null>(null);
export const AuthTestProvider = AuthContext.Provider;

export function useAuth(): Auth {
  const auth = useContext(AuthContext);
  if (!auth) throw new Error('AuthProvider manquant');
  return auth;
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const discovery = useAutoDiscovery(config.issuer);
  const [request, response, promptAsync] = useAuthRequest(
    { clientId: config.clientId, redirectUri, scopes: ['openid'] },
    discovery,
  );
  const [status, setStatus] = useState<Auth['status']>('loading');
  const [roles, setRoles] = useState<string[]>([]);
  const [error, setError] = useState<string | null>(null);
  const tokens = useRef<TokenResponse | null>(null);
  const refreshing = useRef<Promise<string> | null>(null);

  const accept = useCallback(async (next: TokenResponse) => {
    tokens.current = next;
    if (next.refreshToken) await SecureStore.setItemAsync(KEY, next.refreshToken);
    setRoles(rolesFromToken(next.accessToken));
    setError(null);
    setStatus('signedIn');
  }, []);

  const clear = useCallback(async () => {
    tokens.current = null;
    await SecureStore.deleteItemAsync(KEY);
    setRoles([]);
    setStatus('signedOut');
  }, []);

  const getToken = useCallback(
    async (forceRefresh = false) => {
      const current = tokens.current;
      if (!forceRefresh && current && !current.shouldRefresh()) return current.accessToken;
      // Une seule demande de renouvellement à la fois
      refreshing.current ??= (async () => {
        const refreshToken = current?.refreshToken ?? (await SecureStore.getItemAsync(KEY));
        if (!refreshToken || !discovery) throw new Error('Session expirée');
        const next = await refreshAsync({ clientId: config.clientId, refreshToken }, discovery);
        next.refreshToken ??= refreshToken;
        await accept(next);
        return next.accessToken;
      })()
        .catch(async (e) => {
          // Seul un refus de Keycloak ferme la session ; une coupure réseau la conserve.
          if (e?.code === 'invalid_grant') await clear();
          throw e;
        })
        .finally(() => {
          refreshing.current = null;
        });
      return refreshing.current;
    },
    [discovery, accept, clear],
  );

  // Reprise de session au démarrage
  useEffect(() => {
    if (!discovery) return;
    getToken(true).catch(() => setStatus('signedOut'));
  }, [discovery, getToken]);

  // Retour de la page de connexion Keycloak
  useEffect(() => {
    if (response?.type !== 'success' || !discovery || !request?.codeVerifier) return;
    exchangeCodeAsync(
      {
        clientId: config.clientId,
        code: response.params.code,
        redirectUri,
        extraParams: { code_verifier: request.codeVerifier },
      },
      discovery,
    )
      .then(accept)
      .catch(() => setError('La connexion a échoué. Réessayez.'));
  }, [response, discovery, request, accept]);

  const signOut = useCallback(async () => {
    const refreshToken = tokens.current?.refreshToken;
    if (refreshToken && discovery?.endSessionEndpoint) {
      await fetch(discovery.endSessionEndpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: `client_id=${config.clientId}&refresh_token=${encodeURIComponent(refreshToken)}`,
      }).catch(() => undefined);
    }
    await clear();
  }, [discovery, clear]);

  const api = useMemo(() => createApi(createHttp(getToken)), [getToken]);

  return (
    <AuthContext.Provider
      value={{
        status,
        roles,
        error,
        canSignIn: !!request,
        signIn: () => void promptAsync(),
        signOut,
        api,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
