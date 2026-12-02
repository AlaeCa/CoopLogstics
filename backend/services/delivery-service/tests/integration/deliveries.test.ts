import request from 'supertest';
import { createApp } from '../../src/app';
import { deliveryRepository } from '../../src/modules/deliveries/delivery.repository';

jest.mock('../../src/modules/deliveries/delivery.repository', () => ({
  deliveryRepository: {
    create: jest.fn(),
    findById: jest.fn(),
    findMany: jest.fn(),
    updateStatus: jest.fn(),
  },
}));

const repo = jest.mocked(deliveryRepository);

const livraison = {
  id: 1,
  commandeId: 100n,
  tourneeId: 7n,
  statut: 'EN_ATTENTE' as const,
  dateLivraison: null,
  dateCreation: new Date('2026-12-02T10:00:00.000Z'),
  dateMaj: new Date('2026-12-02T10:00:00.000Z'),
};

describe('API /deliveries', () => {
  const app = createApp();

  beforeEach(() => {
    jest.clearAllMocks();
  });

  describe('POST /deliveries', () => {
    it('crée une livraison et répond 201', async () => {
      repo.create.mockResolvedValue(livraison);

      const res = await request(app).post('/deliveries').send({ commandeId: 100, tourneeId: 7 });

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
      const res = await request(app).post('/deliveries').send({ commandeId: 'abc' });

      expect(res.status).toBe(400);
      expect(res.body.code).toBe('VALIDATION_ERROR');
      expect(repo.create).not.toHaveBeenCalled();
    });
  });

  describe('GET /deliveries/:id', () => {
    it('renvoie la livraison', async () => {
      repo.findById.mockResolvedValue(livraison);

      const res = await request(app).get('/deliveries/1');

      expect(res.status).toBe(200);
      expect(res.body.id).toBe(1);
    });

    it('répond 404 si elle n’existe pas', async () => {
      repo.findById.mockResolvedValue(null);

      const res = await request(app).get('/deliveries/999');

      expect(res.status).toBe(404);
      expect(res.body.code).toBe('DELIVERY_NOT_FOUND');
    });

    it('répond 400 si l’id n’est pas un nombre', async () => {
      const res = await request(app).get('/deliveries/abc');

      expect(res.status).toBe(400);
    });
  });

  describe('GET /deliveries', () => {
    it('filtre par tournée', async () => {
      repo.findMany.mockResolvedValue([livraison]);

      const res = await request(app).get('/deliveries?tourneeId=7');

      expect(res.status).toBe(200);
      expect(res.body).toHaveLength(1);
      expect(repo.findMany).toHaveBeenCalledWith({ tourneeId: 7n });
    });
  });

  describe('PATCH /deliveries/:id/status', () => {
    it('passe EN_ATTENTE → EN_COURS', async () => {
      repo.findById.mockResolvedValue(livraison);
      repo.updateStatus.mockResolvedValue({ ...livraison, statut: 'EN_COURS' });

      const res = await request(app).patch('/deliveries/1/status').send({ statut: 'EN_COURS' });

      expect(res.status).toBe(200);
      expect(res.body.statut).toBe('EN_COURS');
      expect(repo.updateStatus).toHaveBeenCalledWith(1, 'EN_COURS', null);
    });

    it('répond 409 sur une transition interdite', async () => {
      repo.findById.mockResolvedValue(livraison);

      const res = await request(app).patch('/deliveries/1/status').send({ statut: 'LIVREE' });

      expect(res.status).toBe(409);
      expect(res.body.code).toBe('INVALID_STATUS_TRANSITION');
      expect(repo.updateStatus).not.toHaveBeenCalled();
    });

    it('répond 400 sur un statut inconnu', async () => {
      const res = await request(app).patch('/deliveries/1/status').send({ statut: 'PERDU' });

      expect(res.status).toBe(400);
    });
  });
});
