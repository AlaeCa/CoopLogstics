import type { Server } from 'node:http';
import { createApp } from './app';
import { env } from './config/env';
import { prisma } from './db/prisma';
import { closeRabbitMQ, connectWithRetry } from './messaging/rabbitmq';
import { startRouteAssignedConsumer } from './modules/deliveries/route-assigned.consumer';
import { ensureBucket } from './storage/s3';

let server: Server | undefined;

async function main(): Promise<void> {
  await ensureBucket();
  const channel = await connectWithRetry();
  await startRouteAssignedConsumer(channel);
  console.log('Connecté à RabbitMQ, écoute de route.assigned');

  server = createApp().listen(env.port, () => {
    console.log(`delivery-service démarré sur le port ${env.port}`);
  });
}

async function shutdown(signal: string): Promise<void> {
  console.log(`${signal} reçu, arrêt en cours...`);
  server?.close();
  await closeRabbitMQ();
  await prisma.$disconnect();
  process.exit(0);
}

process.on('SIGINT', () => void shutdown('SIGINT'));
process.on('SIGTERM', () => void shutdown('SIGTERM'));

main().catch((err) => {
  console.error('Échec du démarrage :', err);
  process.exit(1);
});
