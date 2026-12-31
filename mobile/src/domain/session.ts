export type Profile = 'driver' | 'member';

/** Lecture des rôles pour l'affichage seulement : la sécurité est vérifiée côté serveur. */
export function rolesFromToken(accessToken: string): string[] {
  const part = accessToken.split('.')[1];
  if (!part) return [];
  try {
    const base64 = part.replace(/-/g, '+').replace(/_/g, '/');
    const json = atob(base64.padEnd(Math.ceil(base64.length / 4) * 4, '='));
    const roles = JSON.parse(json)?.realm_access?.roles;
    return Array.isArray(roles) ? roles : [];
  } catch {
    return [];
  }
}

export function profilesFor(roles: string[]): Profile[] {
  const profiles: Profile[] = [];
  if (roles.includes('CHAUFFEUR')) profiles.push('driver');
  if (roles.includes('MEMBRE_COOP') || roles.includes('ADMIN_COOP')) profiles.push('member');
  return profiles;
}
