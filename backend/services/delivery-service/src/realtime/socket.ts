import type { Server as HttpServer } from 'node:http';
import { Server } from 'socket.io';
import { registerTrackingHandlers } from '../modules/tracking/tracking.socket';
import { setIo } from './io';
import { verifyAccessToken } from '../auth/verify-token';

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
  });

  setIo(io);
  return io;
}
