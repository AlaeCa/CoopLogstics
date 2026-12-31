import { generateKeyPair } from 'jose';
import request from 'supertest';
import { createApp } from '../../src/app';
import { deliveryRepository } from '../../src/modules/deliveries/delivery.repository';
import { apiAs, signToken } from '../helpers/auth';

jest.mock('../../src/modules/deliveries/delivery.repository', () => ({
  deliveryRepository: {
    create: jest.fn(),
    findById: jest.fn(),
    findMany: jest.fn(),
    updateStatus: jest.fn(),
    createManyForTournee: jest.fn(),
  },
}));

const deliveries = jest.mocked(deliveryRepository);

describe('Sécurité JWT', () => {
  const app = createApp();

  beforeEach(() => {
    jest.clearAllMocks();
    deliveries.findMany.mockResolvedValue([]);
  });

  async function getWithToken(token: string) {
    return request(app).get('/deliveries').set('Authorization', `Bearer ${token}`);
  }

  describe('Authentification (401)', () => {
    it('refuse une requête sans jeton', async () => {
      const res = await request(app).get('/deliveries');

      expect(res.status).toBe(401);
      expect(res.body.code).toBe('UNAUTHORIZED');
      expect(deliveries.findMany).not.toHaveBeenCalled();
    });

    it('refuse un jeton mal formé', async () => {
      const res = await getWithToken('pas-un-jwt');

      expect(res.status).toBe(401);
      expect(res.body.code).toBe('INVALID_TOKEN');
    });

    it('refuse un jeton expiré', async () => {
      const ilYaUneMinute = Math.floor(Date.now() / 1000) - 60;
      const res = await getWithToken(
        await signToken(['MEMBRE_COOP'], { expiresAt: ilYaUneMinute }),
      );

      expect(res.status).toBe(401);
    });

    it('refuse un jeton émis par un autre serveur (issuer)', async () => {
      const token = await signToken(['MEMBRE_COOP'], { issuer: 'http://pirate.example/realms/x' });

      expect((await getWithToken(token)).status).toBe(401);
    });

    it('refuse un jeton destiné à une autre API (audience)', async () => {
      const token = await signToken(['MEMBRE_COOP'], { audience: 'autre-api' });

      expect((await getWithToken(token)).status).toBe(401);
    });

    it('refuse un jeton signé avec une autre clé', async () => {
      const { privateKey } = await generateKeyPair('RS256');
      const token = await signToken(['PLATEFORME_ADMIN'], { privateKey });

      expect((await getWithToken(token)).status).toBe(401);
    });
  });

  describe('Autorisation par rôle (403)', () => {
    it('refuse la lecture des livraisons à un membre de coopérative', async () => {
      const api = await apiAs(app, 'MEMBRE_COOP');

      expect((await api.get('/deliveries')).status).toBe(403);
      expect(deliveries.findMany).not.toHaveBeenCalled();
    });

    it("interdit à un membre de changer le statut d'une livraison", async () => {
      const api = await apiAs(app, 'MEMBRE_COOP');

      const res = await api.patch('/deliveries/1/status').send({ statut: 'EN_COURS' });

      expect(res.status).toBe(403);
      expect(res.body.code).toBe('FORBIDDEN');
      expect(deliveries.findById).not.toHaveBeenCalled();
    });

    it('interdit à un chauffeur de créer une livraison', async () => {
      const api = await apiAs(app, 'CHAUFFEUR');

      const res = await api.post('/deliveries').send({ commandeId: 1, tourneeId: 1 });

      expect(res.status).toBe(403);
    });

    it('réserve la liste des incidents aux gestionnaires', async () => {
      const chauffeur = await apiAs(app, 'CHAUFFEUR');

      expect((await chauffeur.get('/incidents')).status).toBe(403);
    });
  });
});
