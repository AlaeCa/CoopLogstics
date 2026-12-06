import { z } from 'zod';

export const tourneeIdSchema = z.object({
  tourneeId: z.coerce.bigint().positive(),
});

export const coordinatesSchema = z.object({
  latitude: z.coerce.number().min(-90).max(90),
  longitude: z.coerce.number().min(-180).max(180),
});

export const gpsUpdateSchema = coordinatesSchema.extend(tourneeIdSchema.shape);

export const historyQuerySchema = z.object({
  limit: z.coerce.number().int().min(1).max(500).default(50),
});
