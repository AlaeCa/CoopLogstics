import { Router } from 'express';
import * as controller from './delivery.controller';

export const deliveryRouter = Router();

deliveryRouter.post('/', controller.createDelivery);
deliveryRouter.get('/', controller.listDeliveries);
deliveryRouter.get('/:id', controller.getDelivery);
deliveryRouter.patch('/:id/status', controller.updateDeliveryStatus);
