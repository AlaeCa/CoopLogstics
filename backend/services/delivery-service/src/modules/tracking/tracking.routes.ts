import { Router } from 'express';
import { ROLES } from '../../auth/roles';
import { requireRole } from '../../middlewares/auth';
import { addPosition, getHistory, getLatestPosition } from './tracking.controller';

export const trackingRouter = Router({ mergeParams: true });

trackingRouter.post('/', requireRole(ROLES.CHAUFFEUR), addPosition);
trackingRouter.get('/', getHistory);
trackingRouter.get('/latest', getLatestPosition);
