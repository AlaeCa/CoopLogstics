import type { DestinationInput } from './delivery.schemas';

/** Convertit l'objet `destination` de l'API en colonnes de la table livraison. */
export function toDestinationColumns(destination?: DestinationInput) {
  if (!destination) return {};
  return {
    destinationLibelle: destination.libelle ?? null,
    destinationVille: destination.ville ?? null,
    destinationLatitude: destination.latitude ?? null,
    destinationLongitude: destination.longitude ?? null,
    destinationContact: destination.contact ?? null,
  };
}
