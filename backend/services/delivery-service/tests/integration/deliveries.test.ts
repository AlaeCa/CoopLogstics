import { apiAs, type Api } from '../helpers/auth';
import { createApp } from '../../src/app';
import { deliveryRepository } from '../../src/modules/deliveries/delivery.repository';
import { publishEvent } from '../../src/messaging/publisher';

jest.mock('../../src/modules/deliveries/delivery.repository', () => ({
  deliveryRepository: {
    create: jest.fn(),
    createManyForTournee: jest.fn(),
    findById: jest.fn(),
    findMany: jest.fn(),
    updateStatus: jest.fn(),
  },
}));

jest.mock('../../src/messaging/publisher', () => ({
  publishEvent: jest.fn(),
}));

const repo = jest.mocked(deliveryRepository);
const publish = jest.mocked(publishEvent);

const livraison = {
  id: 1,
  commandeId: 100n,
  tourneeId: 7n,
  statut: 'EN_ATTENTE' as const,
  dateLivraison: null,
  dateCreation: new Date('2026-12-02T10:00:00.000Z'),
  dateMaj: new Date('2026-12-02T10:00:00.000Z'),
  chauffeurId: null,
  destinationLibelle: null,
  destinationVille: null,
  destinationLatitude: null,
  destinationLongitude: null,
  destinationContact: null,
};

describe('API /deliveries', () => {
  const app = createApp();
  let api: Api;

  beforeAll(async () => {
    api = await apiAs(app, 'PLATEFORME_ADMIN');
  });

  beforeEach(() => {
    jest.clearAllMocks();
  });

  describe('POST /deliveries', () => {
    it('crée une livraison et répond 201', async () => {
      repo.create.mockResolvedValue(livraison);

      const res = await api.post('/deliveries').send({ commandeId: 100, tourneeId: 7 });

      expect(res.status).toBe(201);
      expect(res.body).toMatchObject({
        id: 1,
        commandeId: '100',
        tourneeId: '7',
        statut: 'EN_ATTENTE',
      });
      expect(repo.create).toHaveBeenCalledWith({ commandeId: 100n, tourneeId: 7n });
    });

    it('répond 400 si les données sont invalides', async () => {
      const res = await api.post('/deliveries').send({ commandeId: 'abc' });

      expect(res.status).toBe(400);
      expect(res.body.code).toBe('VALIDATION_ERROR');
      expect(repo.create).not.toHaveBeenCalled();
    });
  });

  describe('GET /deliveries/:id', () => {
    it('renvoie la livraison', async () => {
      repo.findById.mockResolvedValue(livraison);

      const res = await api.get('/deliveries/1');

      expect(res.status).toBe(200);
      expect(res.body.id).toBe(1);
    });

    it('répond 404 si elle n’existe pas', async () => {
      repo.findById.mockResolvedValue(null);

      const res = await api.get('/deliveries/999');

      expect(res.status).toBe(404);
      expect(res.body.code).toBe('DELIVERY_NOT_FOUND');
    });

    it('répond 400 si l’id n’est pas un nombre', async () => {
      const res = await api.get('/deliveries/abc');

      expect(res.status).toBe(400);
    });
  });

  describe('GET /deliveries', () => {
    it('filtre par tournée', async () => {
      repo.findMany.mockResolvedValue([livraison]);

      const res = await api.get('/deliveries?tourneeId=7');

      expect(res.status).toBe(200);
      expect(res.body).toHaveLength(1);
      expect(repo.findMany).toHaveBeenCalledWith({ tourneeId: 7n });
    });
  });

  describe('PATCH /deliveries/:id/status', () => {
    it('passe EN_ATTENTE → EN_COURS', async () => {
      repo.findById.mockResolvedValue(livraison);
      repo.updateStatus.mockResolvedValue({ ...livraison, statut: 'EN_COURS' });

      const res = await api.patch('/deliveries/1/status').send({ statut: 'EN_COURS' });

      expect(res.status).toBe(200);
      expect(res.body.statut).toBe('EN_COURS');
      expect(repo.updateStatus).toHaveBeenCalledWith(1, 'EN_COURS', null);
      expect(publish).toHaveBeenCalledTimes(1);
      expect(publish).toHaveBeenCalledWith(
        'delivery.status.changed',
        expect.objectContaining({
          ancienStatut: 'EN_ATTENTE',
          nouveauStatut: 'EN_COURS',
          commandeId: '100',
        }),
      );
    });

    it('répond 409 sur une transition interdite', async () => {
      repo.findById.mockResolvedValue(livraison);

      const res = await api.patch('/deliveries/1/status').send({ statut: 'LIVREE' });

      expect(res.status).toBe(409);
      expect(res.body.code).toBe('INVALID_STATUS_TRANSITION');
      expect(repo.updateStatus).not.toHaveBeenCalled();
      expect(publish).not.toHaveBeenCalled();
    });

    it('publie DeliveryCompleted quand la livraison passe à LIVREE', async () => {
      const enCours = { ...livraison, statut: 'EN_COURS' as const };
      repo.findById.mockResolvedValue(enCours);
      repo.updateStatus.mockResolvedValue({
        ...enCours,
        statut: 'LIVREE',
        dateLivraison: new Date('2026-12-05T15:00:00.000Z'),
      });

      const res = await api.patch('/deliveries/1/status').send({ statut: 'LIVREE' });

      expect(res.status).toBe(200);
      expect(publish).toHaveBeenCalledTimes(2);
      expect(publish).toHaveBeenLastCalledWith(
        'delivery.completed',
        expect.objectContaining({ livraisonId: 1, dateLivraison: '2026-12-05T15:00:00.000Z' }),
      );
    });

    it('répond 400 sur un statut inconnu', async () => {
      const res = await api.patch('/deliveries/1/status').send({ statut: 'PERDU' });

      expect(res.status).toBe(400);
    });
  });
});
