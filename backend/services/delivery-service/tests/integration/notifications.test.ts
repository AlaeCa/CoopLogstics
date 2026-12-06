import { createApp } from '../../src/app';
import { notificationRepository } from '../../src/modules/notifications/notification.repository';
import { apiAs } from '../helpers/auth';

jest.mock('../../src/modules/notifications/notification.repository', () => ({
  notificationRepository: {
    create: jest.fn(),
    findByUser: jest.fn(),
    findPending: jest.fn(),
    markSent: jest.fn(),
  },
}));

const repo = jest.mocked(notificationRepository);

const notification = {
  id: 1,
  utilisateurId: 'chauffeur-1',
  type: 'INFORMATION' as const,
  message: 'Tournée décalée à 14h',
  statut: 'EN_ATTENTE' as const,
  dateEnvoi: null,
};

describe('Notifications (REST)', () => {
  const app = createApp();

  beforeEach(() => jest.clearAllMocks());

  describe('GET /notifications/me', () => {
    it("ne renvoie que les notifications de l'utilisateur du jeton", async () => {
      repo.findByUser.mockResolvedValue([notification]);
      const api = await apiAs(app, 'MEMBRE_COOP');

      const res = await api.get('/notifications/me?statut=EN_ATTENTE');

      expect(res.status).toBe(200);
      expect(res.body).toHaveLength(1);
      expect(repo.findByUser).toHaveBeenCalledWith('utilisateur-test', {
        statut: 'EN_ATTENTE',
        limit: 50,
      });
    });
  });

  describe('POST /notifications', () => {
    it("enregistre la notification EN_ATTENTE si l'utilisateur est hors ligne", async () => {
      repo.create.mockResolvedValue(notification);
      const api = await apiAs(app, 'PLATEFORME_ADMIN');

      const res = await api
        .post('/notifications')
        .send({ utilisateurId: 'chauffeur-1', message: '  Tournée décalée à 14h  ' });

      expect(res.status).toBe(201);
      expect(res.body.statut).toBe('EN_ATTENTE');
      expect(repo.create).toHaveBeenCalledWith({
        utilisateurId: 'chauffeur-1',
        type: 'INFORMATION',
        message: 'Tournée décalée à 14h',
      });
      expect(repo.markSent).not.toHaveBeenCalled();
    });

    it('refuse un message vide (400)', async () => {
      const api = await apiAs(app, 'SERVICE_TECHNIQUE');

      const res = await api.post('/notifications').send({ utilisateurId: 'chauffeur-1' });

      expect(res.status).toBe(400);
      expect(res.body.code).toBe('VALIDATION_ERROR');
    });

    it("interdit à un membre d'envoyer une notification (403)", async () => {
      const api = await apiAs(app, 'MEMBRE_COOP');

      const res = await api
        .post('/notifications')
        .send({ utilisateurId: 'chauffeur-1', message: 'Bonjour' });

      expect(res.status).toBe(403);
      expect(repo.create).not.toHaveBeenCalled();
    });
  });
});
