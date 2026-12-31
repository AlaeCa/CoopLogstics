import { apiAs, type Api } from '../helpers/auth';
import { createApp } from '../../src/app';
import { emitToTournee } from '../../src/realtime/io';
import { positionCache } from '../../src/modules/tracking/tracking.cache';
import { trackingRepository } from '../../src/modules/tracking/tracking.repository';

jest.mock('../../src/modules/tracking/tracking.repository', () => ({
  trackingRepository: {
    create: jest.fn(),
    findLastByTournee: jest.fn(),
    findHistory: jest.fn(),
  },
}));

jest.mock('../../src/modules/deliveries/delivery.repository', () => ({
  deliveryRepository: { countForDriver: jest.fn().mockResolvedValue(1) },
}));

jest.mock('../../src/modules/tracking/tracking.cache', () => ({
  positionCache: { save: jest.fn(), get: jest.fn() },
}));

jest.mock('../../src/realtime/io', () => ({
  emitToTournee: jest.fn(),
  tourneeRoom: (id: string) => `tournee:${id}`,
}));

const repo = jest.mocked(trackingRepository);
const cache = jest.mocked(positionCache);
const emit = jest.mocked(emitToTournee);

const positionEnBase = {
  id: 1,
  tourneeId: 8n,
  latitude: 33.57,
  longitude: -7.59,
  horodatage: new Date('2026-12-06T10:00:00.000Z'),
};

const positionDto = {
  tourneeId: '8',
  latitude: 33.57,
  longitude: -7.59,
  horodatage: '2026-12-06T10:00:00.000Z',
};

describe('Suivi GPS (REST)', () => {
  const app = createApp();
  let api: Api;

  beforeAll(async () => {
    api = await apiAs(app, 'CHAUFFEUR');
  });

  beforeEach(() => jest.clearAllMocks());

  it('POST enregistre la position, la met en cache et la diffuse', async () => {
    repo.create.mockResolvedValue(positionEnBase);

    const res = await api
      .post('/tracking/tournees/8/positions')
      .send({ latitude: 33.57, longitude: -7.59 });

    expect(res.status).toBe(201);
    expect(res.body).toEqual(positionDto);
    expect(repo.create).toHaveBeenCalledWith({ tourneeId: 8n, latitude: 33.57, longitude: -7.59 });
    expect(cache.save).toHaveBeenCalledWith(positionDto);
    expect(emit).toHaveBeenCalledWith('8', 'gps:position', positionDto);
  });

  it('POST refuse une latitude hors limites (400)', async () => {
    const res = await api
      .post('/tracking/tournees/8/positions')
      .send({ latitude: 120, longitude: -7.59 });

    expect(res.status).toBe(400);
    expect(res.body.code).toBe('VALIDATION_ERROR');
    expect(repo.create).not.toHaveBeenCalled();
  });

  it('GET /latest lit Redis sans toucher la base (cache hit)', async () => {
    cache.get.mockResolvedValue(positionDto);

    const res = await api.get('/tracking/tournees/8/positions/latest');

    expect(res.status).toBe(200);
    expect(res.body).toEqual(positionDto);
    expect(repo.findLastByTournee).not.toHaveBeenCalled();
  });

  it('GET /latest lit la base puis remplit le cache (cache miss)', async () => {
    cache.get.mockResolvedValue(null);
    repo.findLastByTournee.mockResolvedValue(positionEnBase);

    const res = await api.get('/tracking/tournees/8/positions/latest');

    expect(res.status).toBe(200);
    expect(repo.findLastByTournee).toHaveBeenCalledWith(8n);
    expect(cache.save).toHaveBeenCalledWith(positionDto);
  });

  it('GET /latest renvoie 404 si aucune position', async () => {
    cache.get.mockResolvedValue(null);
    repo.findLastByTournee.mockResolvedValue(null);

    const res = await api.get('/tracking/tournees/8/positions/latest');

    expect(res.status).toBe(404);
    expect(res.body.code).toBe('POSITION_NOT_FOUND');
  });

  it("GET renvoie l'historique avec la limite demandée", async () => {
    repo.findHistory.mockResolvedValue([positionEnBase]);

    const res = await api.get('/tracking/tournees/8/positions?limit=10');

    expect(res.status).toBe(200);
    expect(res.body).toEqual([positionDto]);
    expect(repo.findHistory).toHaveBeenCalledWith(8n, 10);
  });

  it('refuse un identifiant de tournée invalide (400)', async () => {
    const res = await api.get('/tracking/tournees/abc/positions');

    expect(res.status).toBe(400);
    expect(res.body.code).toBe('VALIDATION_ERROR');
  });
});
