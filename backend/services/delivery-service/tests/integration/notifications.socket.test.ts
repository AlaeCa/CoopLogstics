import { createServer, type Server as HttpServer } from 'node:http';
import type { AddressInfo } from 'node:net';
import type { Server as SocketServer } from 'socket.io';
import { io as connectClient, type Socket as ClientSocket } from 'socket.io-client';
import { notificationRepository } from '../../src/modules/notifications/notification.repository';
import { notify } from '../../src/modules/notifications/notification.service';
import { createSocketServer } from '../../src/realtime/socket';
import { signToken } from '../helpers/auth';

jest.mock('../../src/modules/notifications/notification.repository', () => ({
  notificationRepository: {
    create: jest.fn(),
    findByUser: jest.fn(),
    findPending: jest.fn(),
    markSent: jest.fn(),
  },
}));

const repo = jest.mocked(notificationRepository);

function enAttente(id: number, message: string) {
  return {
    id,
    utilisateurId: 'chauffeur-1',
    type: 'INCIDENT' as const,
    message,
    statut: 'EN_ATTENTE' as const,
    dateEnvoi: null,
  };
}

describe('Notifications (Socket.io)', () => {
  let httpServer: HttpServer;
  let io: SocketServer;
  let url: string;
  const clients: ClientSocket[] = [];

  async function connectAs(sub: string): Promise<ClientSocket> {
    const token = await signToken(['CHAUFFEUR'], { sub });
    const socket = connectClient(url, {
      transports: ['websocket'],
      forceNew: true,
      auth: { token },
    });
    clients.push(socket);
    return socket;
  }

  function connected(socket: ClientSocket): Promise<void> {
    return new Promise((resolve) => socket.once('connect', () => resolve()));
  }

  function nextNotification(socket: ClientSocket) {
    return new Promise<{ id: number; message: string; statut: string }>((resolve) =>
      socket.once('notification', resolve),
    );
  }

  beforeAll((done) => {
    httpServer = createServer();
    io = createSocketServer(httpServer);
    httpServer.listen(0, () => {
      url = `http://localhost:${(httpServer.address() as AddressInfo).port}`;
      done();
    });
  });

  beforeEach(() => {
    jest.clearAllMocks();
    repo.findPending.mockResolvedValue([]);
  });

  afterEach(() => {
    clients.splice(0).forEach((socket) => socket.disconnect());
  });

  afterAll(async () => {
    await io.close();
  });

  it('livre les notifications en attente dès la connexion', async () => {
    repo.findPending.mockResolvedValue([enAttente(3, 'Incident n°3 RESOLU')]);

    const socket = await connectAs('chauffeur-1');
    const recue = await nextNotification(socket);

    expect(recue).toMatchObject({ id: 3, message: 'Incident n°3 RESOLU', statut: 'ENVOYEE' });
    expect(repo.findPending).toHaveBeenCalledWith('chauffeur-1');
    expect(repo.markSent).toHaveBeenCalledWith([3], expect.any(Date));
  });

  it("pousse en direct une notification à l'utilisateur connecté, et à lui seul", async () => {
    const destinataire = await connectAs('chauffeur-1');
    const autre = await connectAs('chauffeur-2');
    await Promise.all([destinataire, autre].map(connected));
    await new Promise((resolve) => setTimeout(resolve, 50));

    const recueParAutre = jest.fn();
    autre.on('notification', recueParAutre);
    repo.create.mockResolvedValue(enAttente(4, 'Tournée décalée'));

    const recue = nextNotification(destinataire);
    const resultat = await notify({
      utilisateurId: 'chauffeur-1',
      type: 'INCIDENT',
      message: 'Tournée décalée',
    });

    expect(resultat.statut).toBe('ENVOYEE');
    await expect(recue).resolves.toMatchObject({ id: 4, statut: 'ENVOYEE' });
    expect(recueParAutre).not.toHaveBeenCalled();
  });

  it("laisse la notification EN_ATTENTE si l'utilisateur est hors ligne", async () => {
    repo.create.mockResolvedValue(enAttente(5, 'Bonjour'));

    const resultat = await notify({
      utilisateurId: 'personne-connectee',
      type: 'INFORMATION',
      message: 'Bonjour',
    });

    expect(resultat.statut).toBe('EN_ATTENTE');
    expect(repo.markSent).not.toHaveBeenCalled();
  });
});
