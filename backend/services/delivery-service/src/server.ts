import { createServer, type Server as HttpServer } from 'node:http';
import type { Server as SocketServer } from 'socket.io';
import { createApp } from './app';
import { closeRedis, connectRedis } from './cache/redis';
import { env } from './config/env';
import { prisma } from './db/prisma';
import { closeRabbitMQ, connectWithRetry } from './messaging/rabbitmq';
import { startRouteAssignedConsumer } from './modules/deliveries/route-assigned.consumer';
import { createSocketServer } from './realtime/socket';
import { ensureBucket } from './storage/s3';

let httpServer: HttpServer | undefined;
let io: SocketServer | undefined;

async function main(): Promise<void> {
  await ensureBucket();

  await connectRedis();
  console.log('Connecté à Redis');

  const channel = await connectWithRetry();
  await startRouteAssignedConsumer(channel);
  console.log('Connecté à RabbitMQ, écoute de route.assigned');

  httpServer = createServer(createApp());
  io = createSocketServer(httpServer);

  httpServer.listen(env.port, () => {
    console.log(`delivery-service démarré sur le port ${env.port} (HTTP + Socket.io)`);
  });
}

async function shutdown(signal: string): Promise<void> {
  console.log(`${signal} reçu, arrêt en cours...`);
  if (io) {
    await io.close();
  } else {
    httpServer?.close();
  }
  await closeRabbitMQ();
  await closeRedis();
  await prisma.$disconnect();
  process.exit(0);
}

process.on('SIGINT', () => void shutdown('SIGINT'));
process.on('SIGTERM', () => void shutdown('SIGTERM'));

main().catch((err) => {
  console.error('Échec du démarrage :', err);
  process.exit(1);
});
