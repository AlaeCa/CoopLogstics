import { z } from 'zod';
import { StatutLivraison } from '@prisma/client';

export const createDeliverySchema = z.object({
  commandeId: z.coerce.bigint().positive(),
  tourneeId: z.coerce.bigint().positive(),
});

export const deliveryIdSchema = z.object({
  id: z.coerce.number().int().positive(),
});

export const listDeliveriesQuerySchema = z.object({
  tourneeId: z.coerce.bigint().positive().optional(),
  statut: z.enum(StatutLivraison).optional(),
});

export const updateStatusSchema = z.object({
  statut: z.enum(StatutLivraison),
});

export type CreateDeliveryInput = z.infer<typeof createDeliverySchema>;
export type ListDeliveriesQuery = z.infer<typeof listDeliveriesQuerySchema>;
