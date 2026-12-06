import { StatutIncident, TypeIncident } from '@prisma/client';
import { z } from 'zod';

export const incidentIdSchema = z.object({
  id: z.coerce.number().int().positive(),
});

export const createIncidentSchema = z.object({
  type: z.enum(TypeIncident),
  description: z.string().trim().min(1).max(500).optional(),
});

export const listIncidentsQuerySchema = z.object({
  statut: z.enum(StatutIncident).optional(),
  type: z.enum(TypeIncident).optional(),
});

export const updateIncidentStatusSchema = z.object({
  statut: z.enum(StatutIncident),
});

export type CreateIncidentInput = z.infer<typeof createIncidentSchema>;
export type ListIncidentsQuery = z.infer<typeof listIncidentsQuerySchema>;
