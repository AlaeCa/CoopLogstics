import { Router } from 'express';
import { GESTIONNAIRES, ROLES } from '../../auth/roles';
import { requireRole } from '../../middlewares/auth';
import * as controller from './delivery.controller';

export const deliveryRouter = Router();

deliveryRouter.post('/', requireRole(ROLES.SERVICE, ...GESTIONNAIRES), controller.createDelivery);
deliveryRouter.get('/', controller.listDeliveries);
deliveryRouter.get('/:id', controller.getDelivery);
deliveryRouter.patch('/:id/assignment', requireRole(...GESTIONNAIRES), controller.assignDelivery);
deliveryRouter.patch(
  '/:id/status',
  requireRole(ROLES.CHAUFFEUR, ...GESTIONNAIRES),
  controller.updateDeliveryStatus,
);
