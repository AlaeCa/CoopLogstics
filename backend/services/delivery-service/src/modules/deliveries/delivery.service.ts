import type { StatutLivraison } from '@prisma/client';
import { AppError } from '../../errors/app-error';
import { deliveryRepository } from './delivery.repository';
import { canTransition } from './delivery.transitions';
import type { CreateDeliveryInput, ListDeliveriesQuery } from './delivery.schemas';

export async function createDelivery(input: CreateDeliveryInput) {
  return deliveryRepository.create(input);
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
  return deliveryRepository.updateStatus(id, statut, dateLivraison);
}
