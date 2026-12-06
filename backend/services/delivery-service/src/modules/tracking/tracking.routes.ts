import { Router } from 'express';
import { addPosition, getHistory, getLatestPosition } from './tracking.controller';

export const trackingRouter = Router({ mergeParams: true });

trackingRouter.post('/', addPosition);
trackingRouter.get('/', getHistory);
trackingRouter.get('/latest', getLatestPosition);
