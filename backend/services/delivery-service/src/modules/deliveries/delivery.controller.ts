import type { Request, Response } from 'express';
import * as service from './delivery.service';
import { toDeliveryDto } from './delivery.mapper';
import {
  createDeliverySchema,
  deliveryIdSchema,
  listDeliveriesQuerySchema,
  updateStatusSchema,
} from './delivery.schemas';

export async function createDelivery(req: Request, res: Response) {
  const input = createDeliverySchema.parse(req.body);
  const livraison = await service.createDelivery(input);
  res.status(201).json(toDeliveryDto(livraison));
}

export async function getDelivery(req: Request, res: Response) {
  const { id } = deliveryIdSchema.parse(req.params);
  const livraison = await service.getDeliveryById(id);
  res.json(toDeliveryDto(livraison));
}

export async function listDeliveries(req: Request, res: Response) {
  const query = listDeliveriesQuerySchema.parse(req.query);
  const livraisons = await service.listDeliveries(query);
  res.json(livraisons.map(toDeliveryDto));
}

export async function updateDeliveryStatus(req: Request, res: Response) {
  const { id } = deliveryIdSchema.parse(req.params);
  const { statut } = updateStatusSchema.parse(req.body);
  const livraison = await service.updateDeliveryStatus(id, statut);
  res.json(toDeliveryDto(livraison));
}
