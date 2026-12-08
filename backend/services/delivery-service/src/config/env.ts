import 'dotenv/config';
import { z } from 'zod';
import { resolveDatabaseUrl, resolveRabbitmqUrl } from './connection-urls';

const envSchema = z
  .object({
    NODE_ENV: z.enum(['development', 'test', 'production']).default('development'),
    PORT: z.coerce.number().int().positive().default(8094),
    S3_ENDPOINT: z.url().optional(),
    S3_REGION: z.string().min(1).optional(),
    AWS_REGION: z.string().min(1).optional(),
    S3_ACCESS_KEY: z.string().min(1).optional(),
    S3_SECRET_KEY: z.string().min(1).optional(),
    S3_BUCKET: z.string().min(1).optional(),
    POD_S3_BUCKET: z.string().min(1).optional(),
    REDIS_URL: z.string().min(1).default('redis://127.0.0.1:6387/1'),
    JWT_ISSUER: z.url().default('http://localhost:8180/realms/cooplogistics'),
    JWT_JWKS_URI: z.url().optional(),
    JWT_AUDIENCE: z.string().min(1).default('order-coop-api'),
  })
  .refine((e) => Boolean(e.S3_ACCESS_KEY) === Boolean(e.S3_SECRET_KEY), {
    message: 'S3_ACCESS_KEY et S3_SECRET_KEY vont ensemble (ou aucun des deux pour le rôle IAM)',
    path: ['S3_SECRET_KEY'],
  });

function loadEnv() {
  const parsed = envSchema.safeParse(process.env);
  if (!parsed.success) {
    console.error('Configuration invalide :', z.flattenError(parsed.error).fieldErrors);
    process.exit(1);
  }
  const data = parsed.data;

  try {
    return {
      nodeEnv: data.NODE_ENV,
      port: data.PORT,
      databaseUrl: resolveDatabaseUrl(),
      rabbitmqUrl: resolveRabbitmqUrl(),
      s3Endpoint: data.S3_ENDPOINT,
      s3Region: data.S3_REGION ?? data.AWS_REGION ?? 'us-east-1',
      s3Credentials:
        data.S3_ACCESS_KEY && data.S3_SECRET_KEY
          ? { accessKeyId: data.S3_ACCESS_KEY, secretAccessKey: data.S3_SECRET_KEY }
          : undefined,
      s3Bucket: data.S3_BUCKET ?? data.POD_S3_BUCKET ?? 'delivery-proofs',
      redisUrl: data.REDIS_URL,
      jwtIssuer: data.JWT_ISSUER,
      jwtJwksUri: data.JWT_JWKS_URI ?? `${data.JWT_ISSUER}/protocol/openid-connect/certs`,
      jwtAudience: data.JWT_AUDIENCE,
    };
  } catch (err) {
    console.error('Configuration invalide :', (err as Error).message);
    process.exit(1);
  }
}

export const env = loadEnv();
