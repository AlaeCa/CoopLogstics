import type { StatutLivraison } from '@prisma/client';

const TRANSITIONS: Record<StatutLivraison, StatutLivraison[]> = {
  EN_ATTENTE: ['EN_COURS', 'ECHEC'],
  EN_COURS: ['LIVREE', 'ECHEC'],
  LIVREE: [],
  ECHEC: [],
};

export function canTransition(from: StatutLivraison, to: StatutLivraison): boolean {
  return TRANSITIONS[from].includes(to);
}
