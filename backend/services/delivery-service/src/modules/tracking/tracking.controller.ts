import { currentUser } from '../../middlewares/auth';
import { assertTourneeAccess } from '../deliveries/delivery.access';
import type { Request, Response } from 'express';
import { AppError } from '../../errors/app-error';
import { coordinatesSchema, historyQuerySchema, tourneeIdSchema } from './tracking.schemas';
import * as service from './tracking.service';

export async function addPosition(req: Request, res: Response) {
  const { tourneeId } = tourneeIdSchema.parse(req.params);
  const { latitude, longitude } = coordinatesSchema.parse(req.body);

  await assertTourneeAccess(tourneeId, currentUser(req));
  const position = await service.recordPosition({ tourneeId, latitude, longitude });
  res.status(201).json(position);
}

export async function getLatestPosition(req: Request, res: Response) {
  const { tourneeId } = tourneeIdSchema.parse(req.params);

  await assertTourneeAccess(tourneeId, currentUser(req));
  const position = await service.getLastPosition(tourneeId);
  if (!position) {
    throw new AppError(404, 'POSITION_NOT_FOUND', `Aucune position pour la tournée ${tourneeId}`);
  }
  res.json(position);
}

export async function getHistory(req: Request, res: Response) {
  const { tourneeId } = tourneeIdSchema.parse(req.params);
  const { limit } = historyQuerySchema.parse(req.query);

  await assertTourneeAccess(tourneeId, currentUser(req));
  res.json(await service.getHistory(tourneeId, limit));
}
