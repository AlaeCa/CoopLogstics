import type { Livraison } from '@prisma/client';

export function toDeliveryDto(livraison: Livraison) {
  return {
    id: livraison.id,
    commandeId: livraison.commandeId.toString(),
    tourneeId: livraison.tourneeId.toString(),
    statut: livraison.statut,
    dateLivraison: livraison.dateLivraison,
    dateCreation: livraison.dateCreation,
    dateMaj: livraison.dateMaj,
  };
}
