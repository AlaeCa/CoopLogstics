import { GESTIONNAIRES, ROLES } from '../../auth/roles';
import { hasAnyRole, type AuthUser } from '../../auth/verify-token';
import { AppError } from '../../errors/app-error';
import { deliveryRepository } from './delivery.repository';
import { getDeliveryById } from './delivery.service';

/** Gestionnaires et comptes techniques : accès à toutes les livraisons. */
function seesEverything(user: AuthUser): boolean {
  return hasAnyRole(user, [...GESTIONNAIRES, ROLES.SERVICE]);
}

function assertKnownReader(user: AuthUser): void {
  if (!seesEverything(user) && !hasAnyRole(user, [ROLES.CHAUFFEUR])) {
    throw new AppError(403, 'FORBIDDEN', 'Accès aux livraisons refusé');
  }
}

/** Un chauffeur ne liste que ses propres livraisons. */
export function scopeToUser<T extends { chauffeurId?: string }>(user: AuthUser, query: T): T {
  assertKnownReader(user);
  return seesEverything(user) ? query : { ...query, chauffeurId: user.sub };
}

/** Répond 404 (et non 403) pour ne pas révéler les livraisons des autres chauffeurs. */
export async function getAccessibleDelivery(id: number, user: AuthUser) {
  assertKnownReader(user);
  const livraison = await getDeliveryById(id);
  if (!seesEverything(user) && livraison.chauffeurId !== user.sub) {
    throw new AppError(404, 'DELIVERY_NOT_FOUND', `Livraison ${id} introuvable`);
  }
  return livraison;
}

export async function assertTourneeAccess(tourneeId: bigint, user: AuthUser): Promise<void> {
  if (seesEverything(user)) return;
  assertKnownReader(user);
  if ((await deliveryRepository.countForDriver(tourneeId, user.sub)) === 0) {
    throw new AppError(403, 'FORBIDDEN', 'Cette tournée ne vous est pas affectée');
  }
}
