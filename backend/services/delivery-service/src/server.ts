import { createApp } from './app';
import { env } from './config/env';
import { prisma } from './db/prisma';

const app = createApp();

const server = app.listen(env.port, () => {
  console.log(`delivery-service démarré sur le port ${env.port}`);
});

async function shutdown(signal: string) {
  console.log(`${signal} reçu, arrêt en cours...`);
  server.close();
  await prisma.$disconnect();
  process.exit(0);
}

process.on('SIGINT', () => void shutdown('SIGINT'));
process.on('SIGTERM', () => void shutdown('SIGTERM'));
