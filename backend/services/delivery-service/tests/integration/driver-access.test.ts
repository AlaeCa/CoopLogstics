import { createApp } from '../../src/app';
import { handleRouteAssigned } from '../../src/modules/deliveries/route-assigned.consumer';
import { deliveryRepository } from '../../src/modules/deliveries/delivery.repository';
import { trackingRepository } from '../../src/modules/tracking/tracking.repository';
import { apiAs, type Api } from '../helpers/auth';

jest.mock('../../src/modules/deliveries/delivery.repository', () => ({
  deliveryRepository: {
    findById: jest.fn(),
    findMany: jest.fn(),
    updateStatus: jest.fn(),
    assign: jest.fn(),
    countForDriver: jest.fn(),
    createManyForTournee: jest.fn(),
  },
}));
jest.mock('../../src/modules/tracking/tracking.repository', () => ({
  trackingRepository: { create: jest.fn(), findHistory: jest.fn() },
}));
jest.mock('../../src/messaging/publisher', () => ({ publishEvent: jest.fn() }));

const repo = jest.mocked(deliveryRepository);
const tracking = jest.mocked(trackingRepository);

const livraison = {
  id: 1,
  commandeId: 100n,
  tourneeId: 7n,
  statut: 'EN_ATTENTE' as const,
  dateLivraison: null,
  dateCreation: new Date(),
  dateMaj: new Date(),
  chauffeurId: 'utilisateur-test',
  destinationLibelle: 'Dépôt',
  destinationVille: 'Meknès',
  destinationLatitude: 33.89,
  destinationLongitude: -5.55,
  destinationContact: null,
};
const dAutrui = { ...livraison, chauffeurId: 'autre-chauffeur' };

describe('Accès chauffeur', () => {
  const app = createApp();
  let chauffeur: Api;
  let admin: Api;

  beforeAll(async () => {
    chauffeur = await apiAs(app, 'CHAUFFEUR');
    admin = await apiAs(app, 'ADMIN_COOP');
  });
  beforeEach(() => jest.clearAllMocks());

  it('force le filtre sur son propre identifiant', async () => {
    repo.findMany.mockResolvedValue([livraison]);

    const res = await chauffeur.get('/deliveries?chauffeurId=autre-chauffeur');

    expect(res.status).toBe(200);
    expect(repo.findMany).toHaveBeenCalledWith({ chauffeurId: 'utilisateur-test' });
    expect(res.body[0].destination).toMatchObject({ ville: 'Meknès', latitude: 33.89 });
  });

  it('masque la livraison d’un autre chauffeur (404)', async () => {
    repo.findById.mockResolvedValue(dAutrui);

    expect((await chauffeur.get('/deliveries/1')).status).toBe(404);
    const res = await chauffeur.patch('/deliveries/1/status').send({ statut: 'EN_COURS' });
    expect(res.status).toBe(404);
    expect(repo.updateStatus).not.toHaveBeenCalled();
    expect((await chauffeur.post('/deliveries/1/incidents').send({ type: 'AUTRE' })).status).toBe(
      404,
    );
  });

  it('refuse une position sur une tournée non affectée (403)', async () => {
    repo.countForDriver.mockResolvedValue(0);

    const res = await chauffeur
      .post('/tracking/tournees/7/positions')
      .send({ latitude: 33, longitude: -5 });

    expect(res.status).toBe(403);
    expect(tracking.create).not.toHaveBeenCalled();
  });

  it('réserve l’affectation aux gestionnaires', async () => {
    repo.findById.mockResolvedValue(dAutrui);
    repo.assign.mockResolvedValue(livraison);

    const refus = await chauffeur.patch('/deliveries/1/assignment').send({ chauffeurId: 'x' });
    const ok = await admin.patch('/deliveries/1/assignment').send({ chauffeurId: 'x' });

    expect(refus.status).toBe(403);
    expect(ok.status).toBe(200);
    expect(repo.assign).toHaveBeenCalledWith(1, { chauffeurId: 'x' });
  });

  it('reprend chauffeur et destinations de l’événement route.assigned', async () => {
    repo.createManyForTournee.mockResolvedValue({ count: 1 });

    await handleRouteAssigned(
      Buffer.from(
        JSON.stringify({
          eventId: 'e',
          tourneeId: 7,
          commandeIds: [100],
          chauffeurId: 'kc-1',
          destinations: [{ commandeId: 100, ville: 'Fès' }],
        }),
      ),
    );

    const assignment = repo.createManyForTournee.mock.calls[0]?.[2];
    expect(assignment?.chauffeurId).toBe('kc-1');
    expect(assignment?.destinations?.get(100n)).toMatchObject({ destinationVille: 'Fès' });
  });
});
