import type { Request, Response } from 'express';
import { currentUser } from '../../middlewares/auth';
import { createNotificationSchema, listNotificationsQuerySchema } from './notification.schemas';
import * as service from './notification.service';

export async function listMine(req: Request, res: Response) {
  const query = listNotificationsQuerySchema.parse(req.query);
  res.json(await service.listForUser(currentUser(req).sub, query));
}

export async function createNotification(req: Request, res: Response) {
  const input = createNotificationSchema.parse(req.body);
  res.status(201).json(await service.notify(input));
}
