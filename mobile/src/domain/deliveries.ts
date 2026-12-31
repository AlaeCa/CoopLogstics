import type { Delivery, DeliveryStatus } from '../api/types';

export const STATUS_LABELS: Record<DeliveryStatus, string> = {
  EN_ATTENTE: 'En attente',
  EN_COURS: 'En cours',
  LIVREE: 'Livrée',
  ECHEC: 'Échec',
};

export const isOpen = (d: Delivery) => d.statut === 'EN_ATTENTE' || d.statut === 'EN_COURS';

const RANK: Record<DeliveryStatus, number> = { EN_COURS: 0, EN_ATTENTE: 1, ECHEC: 2, LIVREE: 3 };

export const sortForDriver = (list: Delivery[]) =>
  [...list].sort((a, b) => RANK[a.statut] - RANK[b.statut] || a.id - b.id);

/** Tournées dont au moins une livraison est en cours : ce sont elles que le GPS alimente. */
export const activeTournees = (list: Delivery[]) => [
  ...new Set(list.filter((d) => d.statut === 'EN_COURS').map((d) => d.tourneeId)),
];

export function directionsUrl(d: Delivery): string | null {
  const to = d.destination;
  if (!to) return null;
  const target =
    to.latitude != null && to.longitude != null
      ? `${to.latitude},${to.longitude}`
      : [to.libelle, to.ville].filter(Boolean).join(', ');
  return target
    ? `https://www.google.com/maps/dir/?api=1&destination=${encodeURIComponent(target)}`
    : null;
}
