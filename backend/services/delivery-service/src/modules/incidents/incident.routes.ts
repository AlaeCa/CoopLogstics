import { Router } from 'express';
import { GESTIONNAIRES, ROLES } from '../../auth/roles';
import { requireRole } from '../../middlewares/auth';
import * as controller from './incident.controller';

export const deliveryIncidentRouter = Router({ mergeParams: true });

deliveryIncidentRouter.post(
  '/',
  requireRole(ROLES.CHAUFFEUR, ...GESTIONNAIRES),
  controller.reportIncident,
);
deliveryIncidentRouter.get('/', controller.listIncidentsForDelivery);

export const incidentRouter = Router();

incidentRouter.use(requireRole(...GESTIONNAIRES));
incidentRouter.get('/', controller.listIncidents);
incidentRouter.get('/:id', controller.getIncident);
incidentRouter.patch('/:id/status', controller.updateIncidentStatus);
