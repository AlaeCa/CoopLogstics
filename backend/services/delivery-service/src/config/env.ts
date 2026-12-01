import 'dotenv/config';

export const env = {
  nodeEnv: process.env.NODE_ENV ?? 'development',
  port: Number(process.env.PORT ?? 8094),
  databaseUrl: process.env.DATABASE_URL ?? '',
};
