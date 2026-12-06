import type { StatutIncident } from '@prisma/client';

const TRANSITIONS: Record<StatutIncident, StatutIncident[]> = {
  OUVERT: ['EN_TRAITEMENT', 'RESOLU'],
  EN_TRAITEMENT: ['RESOLU'],
  RESOLU: [],
};

export function canTransitionIncident(from: StatutIncident, to: StatutIncident): boolean {
  return TRANSITIONS[from].includes(to);
}
