import { Router } from 'express';
import { GESTIONNAIRES, ROLES } from '../../auth/roles';
import { requireRole } from '../../middlewares/auth';
import * as controller from './notification.controller';

export const notificationRouter = Router();

notificationRouter.get('/me', controller.listMine);
notificationRouter.post(
  '/',
  requireRole(ROLES.SERVICE, ...GESTIONNAIRES),
  controller.createNotification,
);
