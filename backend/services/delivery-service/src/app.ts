import express, { type Express } from 'express';
import { deliveryRouter } from './modules/deliveries/delivery.routes';
import { errorHandler } from './middlewares/error-handler';
import { proofRouter } from './modules/proofs/proof.routes';
import path from 'node:path';
import { trackingRouter } from './modules/tracking/tracking.routes';
import { deliveryIncidentRouter, incidentRouter } from './modules/incidents/incident.routes';
import { authenticate } from './middlewares/auth';
import { notificationRouter } from './modules/notifications/notification.routes';

export function createApp(): Express {
  const app = express();

  app.use(express.json());
  app.use(express.static(path.join(__dirname, '..', 'public')));

  app.get('/health', (_req, res) => {
    res.status(200).json({ status: 'UP', service: 'delivery-service' });
  });

  app.use(authenticate);

  app.use('/deliveries', deliveryRouter);
  app.use('/deliveries/:id/proofs', proofRouter);
  app.use('/deliveries/:id/incidents', deliveryIncidentRouter);
  app.use('/incidents', incidentRouter);
  app.use('/tracking/tournees/:tourneeId/positions', trackingRouter);
  app.use('/notifications', notificationRouter);

  app.use((_req, res) => {
    res.status(404).json({ code: 'NOT_FOUND', message: 'Route introuvable' });
  });

  app.use(errorHandler);

  return app;
}
