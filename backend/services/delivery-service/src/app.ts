import express, { type Express } from 'express';
import { deliveryRouter } from './modules/deliveries/delivery.routes';
import { errorHandler } from './middlewares/error-handler';

export function createApp(): Express {
  const app = express();

  app.use(express.json());

  app.get('/health', (_req, res) => {
    res.status(200).json({ status: 'UP', service: 'delivery-service' });
  });

  app.use('/deliveries', deliveryRouter);

  app.use((_req, res) => {
    res.status(404).json({ code: 'NOT_FOUND', message: 'Route introuvable' });
  });

  app.use(errorHandler);

  return app;
}
