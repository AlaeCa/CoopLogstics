import type { Express } from 'express';
import {
  createLocalJWKSet,
  exportJWK,
  generateKeyPair,
  SignJWT,
  type JWTVerifyGetKey,
  type KeyLike,
} from 'jose';
import request from 'supertest';
import { env } from '../../src/config/env';

const KEY_ID = 'cle-de-test';
const keyPair = generateKeyPair('RS256');

const localKeySet = keyPair.then(async ({ publicKey }) =>
  createLocalJWKSet({ keys: [{ ...(await exportJWK(publicKey)), kid: KEY_ID, alg: 'RS256' }] }),
);

export const testGetKey: JWTVerifyGetKey = async (header, token) =>
  (await localKeySet)(header, token);

interface TokenOptions {
  sub?: string;
  issuer?: string;
  audience?: string;
  expiresAt?: number | string;
  privateKey?: KeyLike;
}

export async function signToken(roles: string[], options: TokenOptions = {}): Promise<string> {
  const privateKey = options.privateKey ?? (await keyPair).privateKey;

  return new SignJWT({ realm_access: { roles } })
    .setProtectedHeader({ alg: 'RS256', kid: KEY_ID })
    .setSubject(options.sub ?? 'utilisateur-test')
    .setIssuer(options.issuer ?? env.jwtIssuer)
    .setAudience(options.audience ?? env.jwtAudience)
    .setIssuedAt()
    .setExpirationTime(options.expiresAt ?? '5m')
    .sign(privateKey);
}

export async function apiAs(app: Express, ...roles: string[]) {
  const authorization = `Bearer ${await signToken(roles)}`;

  return {
    get: (url: string) => request(app).get(url).set('Authorization', authorization),
    post: (url: string) => request(app).post(url).set('Authorization', authorization),
    patch: (url: string) => request(app).patch(url).set('Authorization', authorization),
  };
}

export type Api = Awaited<ReturnType<typeof apiAs>>;
