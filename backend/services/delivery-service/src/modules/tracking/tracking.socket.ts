import { assertTourneeAccess } from '../deliveries/delivery.access';
import type { Socket } from 'socket.io';
import { z, ZodError } from 'zod';
import { AppError } from '../../errors/app-error';
import { tourneeRoom } from '../../realtime/io';
import { gpsUpdateSchema, tourneeIdSchema } from './tracking.schemas';
import * as service from './tracking.service';
import { ROLES } from '../../auth/roles';
import { hasAnyRole } from '../../auth/verify-token';

type AckResponse =
  { ok: true; data: unknown } | { ok: false; code: string; message: string; details?: unknown };

type Ack = (response: AckResponse) => void;

function toAckError(err: unknown): AckResponse {
  if (err instanceof ZodError) {
    return {
      ok: false,
      code: 'VALIDATION_ERROR',
      message: 'Données invalides',
      details: z.flattenError(err).fieldErrors,
    };
  }
  if (err instanceof AppError) {
    return { ok: false, code: err.code, message: err.message };
  }
  console.error('Erreur Socket.io :', err);
  return { ok: false, code: 'INTERNAL_ERROR', message: 'Erreur interne du serveur' };
}

function handler<S extends z.ZodType>(schema: S, action: (data: z.infer<S>) => Promise<unknown>) {
  return async (payload: unknown, ack?: Ack) => {
    try {
      const data = await action(schema.parse(payload));
      ack?.({ ok: true, data });
    } catch (err) {
      ack?.(toAckError(err));
    }
  };
}

export function registerTrackingHandlers(socket: Socket): void {
  socket.on(
    'tournee:subscribe',
    handler(tourneeIdSchema, async ({ tourneeId }) => {
      await assertTourneeAccess(tourneeId, socket.data.user);
      await socket.join(tourneeRoom(tourneeId.toString()));
      return service.getLastPosition(tourneeId);
    }),
  );

  socket.on(
    'tournee:unsubscribe',
    handler(tourneeIdSchema, async ({ tourneeId }) => {
      await socket.leave(tourneeRoom(tourneeId.toString()));
      return null;
    }),
  );

  socket.on(
    'gps:update',
    handler(gpsUpdateSchema, async (position) => {
      if (!hasAnyRole(socket.data.user, [ROLES.CHAUFFEUR])) {
        throw new AppError(403, 'FORBIDDEN', 'Seul un chauffeur peut envoyer sa position');
      }
      await assertTourneeAccess(position.tourneeId, socket.data.user);
      return service.recordPosition(position);
    }),
  );
}
