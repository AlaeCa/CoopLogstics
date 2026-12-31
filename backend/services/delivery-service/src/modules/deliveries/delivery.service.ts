import { toDestinationColumns } from './delivery.destination';
import type { TourneeAssignment } from './delivery.repository';
import type { AssignDeliveryInput } from './delivery.schemas';
import type { StatutLivraison } from '@prisma/client';
import { AppError } from '../../errors/app-error';
import { deliveryRepository } from './delivery.repository';
import { canTransition } from './delivery.transitions';
import type { CreateDeliveryInput, ListDeliveriesQuery } from './delivery.schemas';
import { publishEvent } from '../../messaging/publisher';
import { ROUTING_KEYS } from '../../messaging/events';

export async function createDelivery(input: CreateDeliveryInput) {
  const { destination, ...data } = input;
  return deliveryRepository.create({ ...data, ...toDestinationColumns(destination) });
}

export async function assignDelivery(id: number, input: AssignDeliveryInput) {
  await getDeliveryById(id);
  return deliveryRepository.assign(id, {
    ...(input.chauffeurId !== undefined && { chauffeurId: input.chauffeurId }),
    ...toDestinationColumns(input.destination),
  });
}

export async function getDeliveryById(id: number) {
  const livraison = await deliveryRepository.findById(id);
  if (!livraison) {
    throw new AppError(404, 'DELIVERY_NOT_FOUND', `Livraison ${id} introuvable`);
  }
  return livraison;
}

export async function listDeliveries(query: ListDeliveriesQuery) {
  return deliveryRepository.findMany(query);
}

export async function createDeliveriesForTournee(
  tourneeId: bigint,
  commandeIds: bigint[],
  assignment?: TourneeAssignment,
) {
  const result = await deliveryRepository.createManyForTournee(
    tourneeId,
    commandeIds,
    ...(assignment ? [assignment] : []),
  );
  return result.count;
}

export async function updateDeliveryStatus(id: number, statut: StatutLivraison) {
  const livraison = await getDeliveryById(id);

  if (!canTransition(livraison.statut, statut)) {
    throw new AppError(
      409,
      'INVALID_STATUS_TRANSITION',
      `Transition ${livraison.statut} → ${statut} interdite`,
    );
  }

  const dateLivraison = statut === 'LIVREE' ? new Date() : null;
  const updated = await deliveryRepository.updateStatus(id, statut, dateLivraison);

  const reference = {
    livraisonId: updated.id,
    commandeId: updated.commandeId.toString(),
    tourneeId: updated.tourneeId.toString(),
  };

  publishEvent(ROUTING_KEYS.DELIVERY_STATUS_CHANGED, {
    ...reference,
    ancienStatut: livraison.statut,
    nouveauStatut: updated.statut,
  });

  if (updated.statut === 'LIVREE') {
    publishEvent(ROUTING_KEYS.DELIVERY_COMPLETED, {
      ...reference,
      dateLivraison: updated.dateLivraison?.toISOString(),
    });
  }

  return updated;
}
