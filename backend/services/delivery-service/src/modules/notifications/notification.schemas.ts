import { StatutNotification, TypeNotification } from '@prisma/client';
import { z } from 'zod';

export const createNotificationSchema = z.object({
  utilisateurId: z.string().trim().min(1).max(100),
  type: z.enum(TypeNotification).default('INFORMATION'),
  message: z.string().trim().min(1).max(500),
});

export const listNotificationsQuerySchema = z.object({
  statut: z.enum(StatutNotification).optional(),
  limit: z.coerce.number().int().min(1).max(100).default(50),
});

export type CreateNotificationInput = z.infer<typeof createNotificationSchema>;
export type ListNotificationsQuery = z.infer<typeof listNotificationsQuerySchema>;
