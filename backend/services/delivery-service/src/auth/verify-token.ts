import { jwtVerify } from 'jose';
import { z } from 'zod';
import { env } from '../config/env';
import { getKeySet } from './jwks';

export interface AuthUser {
  sub: string;
  roles: string[];
}

const claimsSchema = z.object({
  sub: z.string().min(1),
  realm_access: z.object({ roles: z.array(z.string()) }).optional(),
});

export async function verifyAccessToken(token: string): Promise<AuthUser> {
  const { payload } = await jwtVerify(token, getKeySet(), {
    issuer: env.jwtIssuer,
    audience: env.jwtAudience,
    algorithms: ['RS256'],
  });

  const claims = claimsSchema.parse(payload);
  return { sub: claims.sub, roles: claims.realm_access?.roles ?? [] };
}

export function hasAnyRole(user: AuthUser | undefined, roles: readonly string[]): boolean {
  return user !== undefined && user.roles.some((role) => roles.includes(role));
}
