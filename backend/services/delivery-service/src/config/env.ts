import 'dotenv/config';
import { z } from 'zod';

const envSchema = z.object({
  NODE_ENV: z.enum(['development', 'test', 'production']).default('development'),
  PORT: z.coerce.number().int().positive().default(8094),
  DATABASE_URL: z.string().min(1, 'DATABASE_URL est obligatoire'),
  RABBITMQ_URL: z.string().min(1, 'RABBITMQ_URL est obligatoire'),
  S3_ENDPOINT: z.url().optional(),
  S3_REGION: z.string().default('us-east-1'),
  S3_ACCESS_KEY: z.string().min(1, 'S3_ACCESS_KEY est obligatoire'),
  S3_SECRET_KEY: z.string().min(1, 'S3_SECRET_KEY est obligatoire'),
  S3_BUCKET: z.string().min(1).default('delivery-proofs'),
  REDIS_URL: z.string().min(1).default('redis://127.0.0.1:6387/1'),
  JWT_ISSUER: z.url().default('http://localhost:8180/realms/cooplogistics'),
  JWT_JWKS_URI: z.url().optional(),
  JWT_AUDIENCE: z.string().min(1).default('order-coop-api'),
});

const parsed = envSchema.safeParse(process.env);

if (!parsed.success) {
  console.error('Configuration invalide :', z.flattenError(parsed.error).fieldErrors);
  process.exit(1);
}

export const env = {
  nodeEnv: parsed.data.NODE_ENV,
  port: parsed.data.PORT,
  databaseUrl: parsed.data.DATABASE_URL,
  rabbitmqUrl: parsed.data.RABBITMQ_URL,
  s3Endpoint: parsed.data.S3_ENDPOINT,
  s3Region: parsed.data.S3_REGION,
  s3AccessKey: parsed.data.S3_ACCESS_KEY,
  s3SecretKey: parsed.data.S3_SECRET_KEY,
  s3Bucket: parsed.data.S3_BUCKET,
  redisUrl: parsed.data.REDIS_URL,
  jwtIssuer: parsed.data.JWT_ISSUER,
  jwtJwksUri: parsed.data.JWT_JWKS_URI ?? `${parsed.data.JWT_ISSUER}/protocol/openid-connect/certs`,
  jwtAudience: parsed.data.JWT_AUDIENCE,
};
