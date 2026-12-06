import type { Prisma } from '@prisma/client';
import { prisma } from '../../db/prisma';
import type { ListNotificationsQuery } from './notification.schemas';

export const notificationRepository = {
  async create(data: Prisma.NotificationUncheckedCreateInput) {
    return prisma.notification.create({ data });
  },

  async findByUser(utilisateurId: string, query: ListNotificationsQuery) {
    return prisma.notification.findMany({
      where: { utilisateurId, statut: query.statut },
      orderBy: { id: 'desc' },
      take: query.limit,
    });
  },

  async findPending(utilisateurId: string) {
    return prisma.notification.findMany({
      where: { utilisateurId, statut: 'EN_ATTENTE' },
      orderBy: { id: 'asc' },
    });
  },

  async markSent(ids: number[], dateEnvoi: Date) {
    return prisma.notification.updateMany({
      where: { id: { in: ids } },
      data: { statut: 'ENVOYEE', dateEnvoi },
    });
  },
};
