import { canTransitionIncident } from '../../src/modules/incidents/incident.transitions';

describe('canTransitionIncident', () => {
  it.each([
    ['OUVERT', 'EN_TRAITEMENT', true],
    ['OUVERT', 'RESOLU', true],
    ['EN_TRAITEMENT', 'RESOLU', true],
    ['EN_TRAITEMENT', 'OUVERT', false],
    ['RESOLU', 'OUVERT', false],
    ['RESOLU', 'EN_TRAITEMENT', false],
  ] as const)('%s → %s : %s', (from, to, attendu) => {
    expect(canTransitionIncident(from, to)).toBe(attendu);
  });
});
