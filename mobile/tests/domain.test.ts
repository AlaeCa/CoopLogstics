import type { Delivery } from '../src/api/types';
import { createHttp, errorMessage } from '../src/api/http';
import { activeTournees, directionsUrl, sortForDriver } from '../src/domain/deliveries';
import { profilesFor, rolesFromToken } from '../src/domain/session';

const delivery = (id: number, statut: Delivery['statut'], tourneeId = '7'): Delivery => ({
  id,
  statut,
  tourneeId,
  commandeId: '100',
  dateLivraison: null,
  destination: null,
});

const token = (roles: string[]) =>
  `x.${Buffer.from(JSON.stringify({ realm_access: { roles } })).toString('base64url')}.y`;

test('rôles et profils', () => {
  expect(profilesFor(rolesFromToken(token(['CHAUFFEUR'])))).toEqual(['driver']);
  expect(profilesFor(rolesFromToken(token(['ADMIN_COOP'])))).toEqual(['member']);
  expect(rolesFromToken('illisible')).toEqual([]);
});

test('tri, tournées actives et itinéraire', () => {
  const list = [delivery(1, 'LIVREE'), delivery(2, 'EN_ATTENTE'), delivery(3, 'EN_COURS', '9')];
  expect(sortForDriver(list).map((d) => d.id)).toEqual([3, 2, 1]);
  expect(activeTournees(list)).toEqual(['9']);
  expect(directionsUrl(list[0]!)).toBeNull();
});

test('messages d’erreur des deux backends', () => {
  expect(errorMessage(409, { message: 'Transition interdite' })).toBe('Transition interdite');
  expect(errorMessage(404, { detail: 'Commande introuvable' })).toBe('Commande introuvable');
  expect(errorMessage(429, null, '18')).toContain('18 s');
});

test('un 401 renouvelle le jeton puis rejoue la requête une fois', async () => {
  const getToken = jest.fn(async (force?: boolean) => (force ? 'neuf' : 'ancien'));
  const fetchMock = jest
    .spyOn(global, 'fetch')
    .mockResolvedValueOnce({ status: 401, ok: false } as Response)
    .mockResolvedValueOnce({ status: 200, ok: true, json: async () => [1] } as Response);

  await expect(createHttp(getToken)('GET', '/deliveries')).resolves.toEqual([1]);
  expect(fetchMock.mock.calls[1]![1]!.headers).toMatchObject({ Authorization: 'Bearer neuf' });
  fetchMock.mockRestore();
});
