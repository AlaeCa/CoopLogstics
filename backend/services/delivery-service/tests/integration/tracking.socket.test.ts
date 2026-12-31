import { createServer, type Server as HttpServer } from 'node:http';
import type { AddressInfo } from 'node:net';
import type { Server as SocketServer } from 'socket.io';
import { io as connectClient, type Socket as ClientSocket } from 'socket.io-client';
import { positionCache } from '../../src/modules/tracking/tracking.cache';
import { trackingRepository } from '../../src/modules/tracking/tracking.repository';
import { createSocketServer } from '../../src/realtime/socket';
import { signToken } from '../helpers/auth';

jest.mock('../../src/modules/tracking/tracking.repository', () => ({
  trackingRepository: {
    create: jest.fn(),
    findLastByTournee: jest.fn(),
    findHistory: jest.fn(),
  },
}));

jest.mock('../../src/modules/notifications/notification.repository', () => ({
  notificationRepository: { findPending: jest.fn().mockResolvedValue([]) },
}));

jest.mock('../../src/modules/deliveries/delivery.repository', () => ({
  deliveryRepository: { countForDriver: jest.fn().mockResolvedValue(1) },
}));

jest.mock('../../src/modules/tracking/tracking.cache', () => ({
  positionCache: { save: jest.fn(), get: jest.fn() },
}));

const repo = jest.mocked(trackingRepository);
const cache = jest.mocked(positionCache);

describe('Suivi GPS (Socket.io)', () => {
  let httpServer: HttpServer;
  let io: SocketServer;
  let url: string;
  const clients: ClientSocket[] = [];

  function connect(token?: string): Promise<ClientSocket> {
    return new Promise((resolve, reject) => {
      const socket = connectClient(url, {
        transports: ['websocket'],
        forceNew: true,
        auth: token ? { token } : {},
      });
      clients.push(socket);
      socket.once('connect', () => resolve(socket));
      socket.once('connect_error', reject);
    });
  }

  async function connectAs(...roles: string[]): Promise<ClientSocket> {
    return connect(await signToken(roles));
  }

  beforeAll((done) => {
    httpServer = createServer();
    io = createSocketServer(httpServer);
    httpServer.listen(0, () => {
      const { port } = httpServer.address() as AddressInfo;
      url = `http://localhost:${port}`;
      done();
    });
  });

  afterEach(() => {
    clients.splice(0).forEach((socket) => socket.disconnect());
    jest.clearAllMocks();
  });

  afterAll(async () => {
    await io.close();
  });

  it('refuse la connexion sans jeton', async () => {
    await expect(connect()).rejects.toThrow('UNAUTHORIZED');
  });

  it('refuse la connexion avec un jeton invalide', async () => {
    await expect(connect('pas-un-jwt')).rejects.toThrow('INVALID_TOKEN');
  });

  it('diffuse la position du chauffeur aux abonnés de la tournée', async () => {
    cache.get.mockResolvedValue(null);
    repo.findLastByTournee.mockResolvedValue(null);
    repo.create.mockResolvedValue({
      id: 1,
      tourneeId: 8n,
      latitude: 33.57,
      longitude: -7.59,
      horodatage: new Date('2026-12-06T10:00:00.000Z'),
    });

    const client = await connectAs('ADMIN_COOP');
    const chauffeur = await connectAs('CHAUFFEUR');

    const abonnement = await client.emitWithAck('tournee:subscribe', { tourneeId: '8' });
    expect(abonnement).toEqual({ ok: true, data: null });

    const recue = new Promise((resolve) => client.once('gps:position', resolve));
    const ack = await chauffeur.emitWithAck('gps:update', {
      tourneeId: 8,
      latitude: 33.57,
      longitude: -7.59,
    });

    expect(ack.ok).toBe(true);
    await expect(recue).resolves.toEqual({
      tourneeId: '8',
      latitude: 33.57,
      longitude: -7.59,
      horodatage: '2026-12-06T10:00:00.000Z',
    });
  });

  it("interdit à un non-chauffeur d'envoyer une position", async () => {
    const membre = await connectAs('MEMBRE_COOP');

    const ack = await membre.emitWithAck('gps:update', {
      tourneeId: 8,
      latitude: 33.57,
      longitude: -7.59,
    });

    expect(ack).toEqual(expect.objectContaining({ ok: false, code: 'FORBIDDEN' }));
    expect(repo.create).not.toHaveBeenCalled();
  });

  it("renvoie une erreur de validation dans l'accusé de réception", async () => {
    const chauffeur = await connectAs('CHAUFFEUR');

    const ack = await chauffeur.emitWithAck('gps:update', { tourneeId: 8, latitude: 999 });

    expect(ack).toEqual(expect.objectContaining({ ok: false, code: 'VALIDATION_ERROR' }));
    expect(repo.create).not.toHaveBeenCalled();
  });
});
