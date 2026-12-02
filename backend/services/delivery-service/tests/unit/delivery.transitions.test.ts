import { canTransition } from '../../src/modules/deliveries/delivery.transitions';

describe('canTransition', () => {
  it.each([
    ['EN_ATTENTE', 'EN_COURS', true],
    ['EN_ATTENTE', 'ECHEC', true],
    ['EN_COURS', 'LIVREE', true],
    ['EN_COURS', 'ECHEC', true],
    ['EN_ATTENTE', 'LIVREE', false],
    ['LIVREE', 'EN_COURS', false],
    ['ECHEC', 'EN_COURS', false],
    ['EN_COURS', 'EN_ATTENTE', false],
  ] as const)('%s → %s : %s', (from, to, expected) => {
    expect(canTransition(from, to)).toBe(expected);
  });
});
