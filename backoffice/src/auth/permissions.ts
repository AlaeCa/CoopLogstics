// Droits par écran, alignés sur api-gateway/GatewaySecurity.java.
// "gateway: false" = la gateway refuse aujourd'hui ces routes (anyExchange().denyAll()).

export const ROLES = {
  MEMBER: 'MEMBRE_COOP',
  ADMIN: 'ADMIN_COOP',
  PLATFORM: 'PLATEFORME_ADMIN',
  TECH: 'SERVICE_TECHNIQUE',
} as const;

export const ROLE_LABELS: Record<string, string> = {
  MEMBRE_COOP: 'Membre coopérative',
  ADMIN_COOP: 'Admin coopérative',
  PLATEFORME_ADMIN: 'Admin plateforme',
  SERVICE_TECHNIQUE: 'Service technique',
};

const BUSINESS = [ROLES.MEMBER, ROLES.ADMIN, ROLES.PLATFORM];

export interface PageAccess {
  /** Rôles autorisés par la gateway ; vide = page sans appel API. */
  roles: string[];
  /** false si la gateway ne publie pas encore ces routes. */
  gateway: boolean;
}

export const PAGE_ACCESS: Record<string, PageAccess> = {
  '/': { roles: [], gateway: true },
  '/cooperatives': { roles: BUSINESS, gateway: true },
  '/orders': { roles: BUSINESS, gateway: true },
  '/fleet': { roles: BUSINESS, gateway: false },
  '/drivers': { roles: BUSINESS, gateway: false },
  '/simulations': { roles: BUSINESS, gateway: false },
  '/routes': { roles: BUSINESS, gateway: false },
  '/validations': { roles: BUSINESS, gateway: false },
  '/cost-allocation': { roles: BUSINESS, gateway: false },
  '/deliveries': { roles: BUSINESS, gateway: false },
  '/settings': { roles: [], gateway: true },
};

export type AccessState = 'ok' | 'not-exposed' | 'forbidden' | 'login-required';

export function accessFor(path: string, authenticated: boolean, roles: string[]): AccessState {
  const rule = PAGE_ACCESS[path];
  if (!rule || rule.roles.length === 0) return 'ok';
  if (!rule.gateway) return 'not-exposed';
  if (!authenticated) return 'login-required';
  return rule.roles.some((r) => roles.includes(r)) ? 'ok' : 'forbidden';
}
