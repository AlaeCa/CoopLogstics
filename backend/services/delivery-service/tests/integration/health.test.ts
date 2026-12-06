import request from 'supertest';
import { createApp } from '../../src/app';
import { apiAs } from '../helpers/auth';

describe('GET /health', () => {
  it('répond 200 avec le statut UP, sans jeton', async () => {
    const res = await request(createApp()).get('/health');

    expect(res.status).toBe(200);
    expect(res.body).toEqual({ status: 'UP', service: 'delivery-service' });
  });

  it('répond 404 sur une route inconnue (utilisateur connecté)', async () => {
    const api = await apiAs(createApp(), 'MEMBRE_COOP');

    const res = await api.get('/route-inexistante');

    expect(res.status).toBe(404);
  });
});
