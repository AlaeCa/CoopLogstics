import { apiAs, type Api } from '../helpers/auth';
import { createApp } from '../../src/app';
import { publishEvent } from '../../src/messaging/publisher';
import { deliveryRepository } from '../../src/modules/deliveries/delivery.repository';
import { incidentRepository } from '../../src/modules/incidents/incident.repository';
import { notify } from '../../src/modules/notifications/notification.service';
import { emitToTournee } from '../../src/realtime/io';

jest.mock('../../src/modules/deliveries/delivery.repository', () => ({
  deliveryRepository: {
    create: jest.fn(),
    findById: jest.fn(),
    findMany: jest.fn(),
    updateStatus: jest.fn(),
    createManyForTournee: jest.fn(),
  },
}));

jest.mock('../../src/modules/incidents/incident.repository', () => ({
  incidentRepository: {
    create: jest.fn(),
    findById: jest.fn(),
    findByLivraison: jest.fn(),
    findMany: jest.fn(),
    updateStatus: jest.fn(),
  },
}));

jest.mock('../../src/modules/notifications/notification.service', () => ({ notify: jest.fn() }));

jest.mock('../../src/messaging/publisher', () => ({ publishEvent: jest.fn() }));

jest.mock('../../src/realtime/io', () => ({
  emitToTournee: jest.fn(),
  tourneeRoom: (id: string) => `tournee:${id}`,
}));

const deliveries = jest.mocked(deliveryRepository);
const incidents = jest.mocked(incidentRepository);
const publish = jest.mocked(publishEvent);
const emit = jest.mocked(emitToTournee);
const notifyMock = jest.mocked(notify);

const livraison = {
  id: 1,
  commandeId: 100n,
  tourneeId: 7n,
  statut: 'EN_COURS' as const,
  dateLivraison: null,
  dateCreation: new Date('2026-12-07T10:00:00.000Z'),
  dateMaj: new Date('2026-12-07T10:00:00.000Z'),
  chauffeurId: null,
  destinationLibelle: null,
  destinationVille: null,
  destinationLatitude: null,
  destinationLongitude: null,
  destinationContact: null,
};

const incident = {
  id: 5,
  livraisonId: 1,
  type: 'CLIENT_ABSENT' as const,
  description: 'Personne au 3e étage',
  dateSignalement: new Date('2026-12-07T11:00:00.000Z'),
  statut: 'OUVERT' as const,
  signalePar: 'chauffeur-1',
};

describe('Incidents', () => {
  const app = createApp();
  let api: Api;

  beforeAll(async () => {
    api = await apiAs(app, 'PLATEFORME_ADMIN');
  });

  beforeEach(() => jest.clearAllMocks());

  describe('POST /deliveries/:id/incidents', () => {
    it('signale un incident, publie un événement et prévient la carte', async () => {
      deliveries.findById.mockResolvedValue(livraison);
      incidents.create.mockResolvedValue(incident);

      const res = await api
        .post('/deliveries/1/incidents')
        .send({ type: 'CLIENT_ABSENT', description: '  Personne au 3e étage  ' });

      expect(res.status).toBe(201);
      expect(res.body).toMatchObject({ id: 5, type: 'CLIENT_ABSENT', statut: 'OUVERT' });
      expect(incidents.create).toHaveBeenCalledWith({
        livraisonId: 1,
        type: 'CLIENT_ABSENT',
        description: 'Personne au 3e étage',
        signalePar: 'utilisateur-test',
      });
      expect(publish).toHaveBeenCalledWith(
        'delivery.incident.reported',
        expect.objectContaining({ incidentId: 5, commandeId: '100', tourneeId: '7' }),
      );
      expect(emit).toHaveBeenCalledWith('7', 'incident:reported', incident);
    });

    it('refuse un type inconnu (400)', async () => {
      const res = await api.post('/deliveries/1/incidents').send({ type: 'METEO' });

      expect(res.status).toBe(400);
      expect(res.body.code).toBe('VALIDATION_ERROR');
      expect(incidents.create).not.toHaveBeenCalled();
    });

    it('renvoie 404 si la livraison n’existe pas', async () => {
      deliveries.findById.mockResolvedValue(null);

      const res = await api.post('/deliveries/99/incidents').send({ type: 'AUTRE' });

      expect(res.status).toBe(404);
      expect(res.body.code).toBe('DELIVERY_NOT_FOUND');
    });

    it('refuse un incident sur une livraison terminée (409)', async () => {
      deliveries.findById.mockResolvedValue({ ...livraison, statut: 'LIVREE' });

      const res = await api.post('/deliveries/1/incidents').send({ type: 'AUTRE' });

      expect(res.status).toBe(409);
      expect(res.body.code).toBe('DELIVERY_CLOSED');
      expect(publish).not.toHaveBeenCalled();
    });
  });

  describe('GET /incidents', () => {
    it('filtre par statut', async () => {
      incidents.findMany.mockResolvedValue([incident]);

      const res = await api.get('/incidents?statut=OUVERT');

      expect(res.status).toBe(200);
      expect(res.body).toHaveLength(1);
      expect(incidents.findMany).toHaveBeenCalledWith({ statut: 'OUVERT' });
    });
  });

  describe('PATCH /incidents/:id/status', () => {
    it('résout un incident et publie delivery.incident.resolved', async () => {
      incidents.findById.mockResolvedValue(incident);
      incidents.updateStatus.mockResolvedValue({ ...incident, statut: 'RESOLU' });

      const res = await api.patch('/incidents/5/status').send({ statut: 'RESOLU' });

      expect(res.status).toBe(200);
      expect(res.body.statut).toBe('RESOLU');
      expect(publish).toHaveBeenCalledWith(
        'delivery.incident.resolved',
        expect.objectContaining({ incidentId: 5 }),
      );
      expect(notifyMock).toHaveBeenCalledWith({
        utilisateurId: 'chauffeur-1',
        type: 'INCIDENT',
        message: 'Votre incident n°5 est maintenant RESOLU',
      });
    });

    it('répond quand même si la notification échoue', async () => {
      incidents.findById.mockResolvedValue(incident);
      incidents.updateStatus.mockResolvedValue({ ...incident, statut: 'EN_TRAITEMENT' });
      notifyMock.mockRejectedValueOnce(new Error('base indisponible'));
      jest.spyOn(console, 'error').mockImplementationOnce(() => {});

      const res = await api.patch('/incidents/5/status').send({ statut: 'EN_TRAITEMENT' });

      expect(res.status).toBe(200);
      expect(res.body.statut).toBe('EN_TRAITEMENT');
    });

    it('refuse de rouvrir un incident résolu (409)', async () => {
      incidents.findById.mockResolvedValue({ ...incident, statut: 'RESOLU' });

      const res = await api.patch('/incidents/5/status').send({ statut: 'OUVERT' });

      expect(res.status).toBe(409);
      expect(res.body.code).toBe('INVALID_STATUS_TRANSITION');
      expect(incidents.updateStatus).not.toHaveBeenCalled();
      expect(notifyMock).not.toHaveBeenCalled();
    });

    it('renvoie 404 pour un incident inconnu', async () => {
      incidents.findById.mockResolvedValue(null);

      const res = await api.patch('/incidents/42/status').send({ statut: 'RESOLU' });

      expect(res.status).toBe(404);
      expect(res.body.code).toBe('INCIDENT_NOT_FOUND');
    });
  });
});
