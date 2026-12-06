import { Redis } from 'ioredis';
import { env } from '../config/env';

export const redis = new Redis(env.redisUrl, {
  lazyConnect: true,
  maxRetriesPerRequest: 3,
});

redis.on('error', (err) => {
  console.error('Erreur Redis :', err.message);
});

export async function connectRedis(): Promise<void> {
  await redis.connect();
}

export async function closeRedis(): Promise<void> {
  if (redis.status === 'ready') {
    await redis.quit();
  }
}
