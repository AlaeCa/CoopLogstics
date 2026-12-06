import type { Server as HttpServer } from 'node:http';
import { Server, type Socket } from 'socket.io';
import { verifyAccessToken } from '../auth/verify-token';
import { deliverPending } from '../modules/notifications/notification.service';
import { registerTrackingHandlers } from '../modules/tracking/tracking.socket';
import { setIo, userRoom } from './io';

async function joinPersonalRoom(socket: Socket): Promise<void> {
  const { sub } = socket.data.user;
  await socket.join(userRoom(sub));

  try {
    const envoyees = await deliverPending(sub);
    if (envoyees.length > 0) {
      console.log(`${envoyees.length} notification(s) en attente livrée(s) à ${sub}`);
    }
  } catch (err) {
    console.error(`Livraison des notifications en attente impossible pour ${sub} :`, err);
  }
}

export function createSocketServer(httpServer: HttpServer): Server {
  const io = new Server(httpServer, { cors: { origin: '*' } });

  io.use(async (socket, next) => {
    const token: unknown = socket.handshake.auth.token;
    if (typeof token !== 'string') {
      next(new Error('UNAUTHORIZED'));
      return;
    }

    try {
      socket.data.user = await verifyAccessToken(token);
      next();
    } catch {
      next(new Error('INVALID_TOKEN'));
    }
  });

  io.on('connection', (socket) => {
    console.log(`Socket connecté : ${socket.id} (utilisateur ${socket.data.user.sub})`);
    registerTrackingHandlers(socket);

    socket.on('disconnect', (reason) => {
      console.log(`Socket déconnecté : ${socket.id} (${reason})`);
    });

    void joinPersonalRoom(socket);
  });

  setIo(io);
  return io;
}
