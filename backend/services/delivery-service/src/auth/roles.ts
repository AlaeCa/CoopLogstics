export const ROLES = {
  CHAUFFEUR: 'CHAUFFEUR',
  MEMBRE: 'MEMBRE_COOP',
  ADMIN: 'ADMIN_COOP',
  PLATEFORME: 'PLATEFORME_ADMIN',
  SERVICE: 'SERVICE_TECHNIQUE',
} as const;

export type Role = (typeof ROLES)[keyof typeof ROLES];

export const GESTIONNAIRES: Role[] = [ROLES.ADMIN, ROLES.PLATEFORME];
