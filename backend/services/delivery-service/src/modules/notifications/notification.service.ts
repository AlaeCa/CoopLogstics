import type { Notification } from '@prisma/client';
import { emitToUser, isUserOnline } from '../../realtime/io';
import { notificationRepository } from './notification.repository';
import type { CreateNotificationInput, ListNotificationsQuery } from './notification.schemas';

export const NOTIFICATION_EVENT = 'notification';

async function deliver(notifications: Notification[]): Promise<Notification[]> {
  if (notifications.length === 0) return [];

  const dateEnvoi = new Date();
  await notificationRepository.markSent(
    notifications.map((n) => n.id),
    dateEnvoi,
  );

  const envoyees = notifications.map((n) => ({ ...n, statut: 'ENVOYEE' as const, dateEnvoi }));
  for (const notification of envoyees) {
    emitToUser(notification.utilisateurId, NOTIFICATION_EVENT, notification);
  }
  return envoyees;
}

export async function notify(input: CreateNotificationInput): Promise<Notification> {
  const notification = await notificationRepository.create(input);

  if (!(await isUserOnline(input.utilisateurId))) {
    return notification;
  }

  const [envoyee] = await deliver([notification]);
  return envoyee ?? notification;
}

export async function deliverPending(utilisateurId: string): Promise<Notification[]> {
  return deliver(await notificationRepository.findPending(utilisateurId));
}

export async function listForUser(utilisateurId: string, query: ListNotificationsQuery) {
  return notificationRepository.findByUser(utilisateurId, query);
}
