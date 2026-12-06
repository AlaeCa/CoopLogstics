import { createRemoteJWKSet, type JWTVerifyGetKey } from 'jose';
import { env } from '../config/env';

let keySet: JWTVerifyGetKey | undefined;

export function getKeySet(): JWTVerifyGetKey {
  keySet ??= createRemoteJWKSet(new URL(env.jwtJwksUri));
  return keySet;
}
