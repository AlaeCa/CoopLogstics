import type { Livraison } from '@prisma/client';

function toDestinationDto(l: Livraison) {
  const destination = {
    libelle: l.destinationLibelle ?? null,
    ville: l.destinationVille ?? null,
    latitude: l.destinationLatitude ?? null,
    longitude: l.destinationLongitude ?? null,
    contact: l.destinationContact ?? null,
  };
  return Object.values(destination).some((v) => v !== null) ? destination : null;
}

export function toDeliveryDto(livraison: Livraison) {
  return {
    id: livraison.id,
    commandeId: livraison.commandeId.toString(),
    tourneeId: livraison.tourneeId.toString(),
    statut: livraison.statut,
    dateLivraison: livraison.dateLivraison,
    dateCreation: livraison.dateCreation,
    dateMaj: livraison.dateMaj,
    chauffeurId: livraison.chauffeurId ?? null,
    destination: toDestinationDto(livraison),
  };
}
