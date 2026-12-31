import { z } from 'zod';
import { StatutLivraison } from '@prisma/client';

export const chauffeurIdSchema = z.string().trim().min(1).max(100);

export const destinationSchema = z.object({
  libelle: z.string().trim().min(1).max(200).optional(),
  ville: z.string().trim().min(1).max(100).optional(),
  latitude: z.number().min(-90).max(90).optional(),
  longitude: z.number().min(-180).max(180).optional(),
  contact: z.string().trim().min(1).max(100).optional(),
});

export const createDeliverySchema = z.object({
  commandeId: z.coerce.bigint().positive(),
  tourneeId: z.coerce.bigint().positive(),
  chauffeurId: chauffeurIdSchema.optional(),
  destination: destinationSchema.optional(),
});

export const assignDeliverySchema = z
  .object({
    chauffeurId: chauffeurIdSchema.nullable().optional(),
    destination: destinationSchema.optional(),
  })
  .refine((v) => v.chauffeurId !== undefined || v.destination !== undefined, {
    message: 'chauffeurId ou destination est obligatoire',
  });

export const deliveryIdSchema = z.object({
  id: z.coerce.number().int().positive(),
});

export const listDeliveriesQuerySchema = z.object({
  tourneeId: z.coerce.bigint().positive().optional(),
  statut: z.enum(StatutLivraison).optional(),
  chauffeurId: chauffeurIdSchema.optional(),
});

export const updateStatusSchema = z.object({
  statut: z.enum(StatutLivraison),
});

export type CreateDeliveryInput = z.infer<typeof createDeliverySchema>;
export type AssignDeliveryInput = z.infer<typeof assignDeliverySchema>;
export type DestinationInput = z.infer<typeof destinationSchema>;
export type ListDeliveriesQuery = z.infer<typeof listDeliveriesQuerySchema>;
