import { getAccessibleDelivery } from '../deliveries/delivery.access';
import type { Request, Response } from 'express';
import { currentUser } from '../../middlewares/auth';
import { deliveryIdSchema } from '../deliveries/delivery.schemas';
import {
  createIncidentSchema,
  incidentIdSchema,
  listIncidentsQuerySchema,
  updateIncidentStatusSchema,
} from './incident.schemas';
import * as service from './incident.service';

export async function reportIncident(req: Request, res: Response) {
  const { id } = deliveryIdSchema.parse(req.params);
  const input = createIncidentSchema.parse(req.body);

  await getAccessibleDelivery(id, currentUser(req));
  res.status(201).json(await service.reportIncident(id, input, currentUser(req).sub));
}

export async function listIncidentsForDelivery(req: Request, res: Response) {
  const { id } = deliveryIdSchema.parse(req.params);
  await getAccessibleDelivery(id, currentUser(req));
  res.json(await service.listIncidentsForDelivery(id));
}

export async function listIncidents(req: Request, res: Response) {
  const query = listIncidentsQuerySchema.parse(req.query);
  res.json(await service.listIncidents(query));
}

export async function getIncident(req: Request, res: Response) {
  const { id } = incidentIdSchema.parse(req.params);
  res.json(await service.getIncidentById(id));
}

export async function updateIncidentStatus(req: Request, res: Response) {
  const { id } = incidentIdSchema.parse(req.params);
  const { statut } = updateIncidentStatusSchema.parse(req.body);

  res.json(await service.updateIncidentStatus(id, statut));
}
