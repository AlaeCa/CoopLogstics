import type { Request, RequestHandler } from 'express';
import type { Role } from '../auth/roles';
import { hasAnyRole, verifyAccessToken, type AuthUser } from '../auth/verify-token';
import { AppError } from '../errors/app-error';

declare module 'express-serve-static-core' {
  interface Request {
    user?: AuthUser;
  }
}

export const authenticate: RequestHandler = async (req, _res, next) => {
  const header = req.headers.authorization;
  if (!header?.startsWith('Bearer ')) {
    throw new AppError(401, 'UNAUTHORIZED', "Jeton d'accès manquant");
  }

  try {
    req.user = await verifyAccessToken(header.slice('Bearer '.length));
  } catch {
    throw new AppError(401, 'INVALID_TOKEN', "Jeton d'accès invalide ou expiré");
  }

  next();
};

export function requireRole(...roles: Role[]): RequestHandler {
  return (req, _res, next) => {
    if (!hasAnyRole(req.user, roles)) {
      throw new AppError(403, 'FORBIDDEN', `Accès réservé aux rôles : ${roles.join(', ')}`);
    }
    next();
  };
}

export function currentUser(req: Request): AuthUser {
  if (!req.user) {
    throw new AppError(401, 'UNAUTHORIZED', 'Utilisateur non authentifié');
  }
  return req.user;
}
