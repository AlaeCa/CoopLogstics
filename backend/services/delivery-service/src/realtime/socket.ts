import type { Server as HttpServer } from 'node:http';
import { Server } from 'socket.io';
import { registerTrackingHandlers } from '../modules/tracking/tracking.socket';
import { setIo } from './io';

export function createSocketServer(httpServer: HttpServer): Server {
  const io = new Server(httpServer, { cors: { origin: '*' } });

  io.on('connection', (socket) => {
    console.log(`Socket connecté : ${socket.id}`);
    registerTrackingHandlers(socket);

    socket.on('disconnect', (reason) => {
      console.log(`Socket déconnecté : ${socket.id} (${reason})`);
    });
  });

  setIo(io);
  return io;
}
