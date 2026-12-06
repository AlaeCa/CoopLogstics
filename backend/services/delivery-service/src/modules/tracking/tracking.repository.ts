import { prisma } from '../../db/prisma';

export interface NewPosition {
  tourneeId: bigint;
  latitude: number;
  longitude: number;
}

export const trackingRepository = {
  async create(data: NewPosition) {
    return prisma.positionGps.create({ data });
  },

  async findLastByTournee(tourneeId: bigint) {
    return prisma.positionGps.findFirst({
      where: { tourneeId },
      orderBy: { horodatage: 'desc' },
    });
  },

  async findHistory(tourneeId: bigint, limit: number) {
    return prisma.positionGps.findMany({
      where: { tourneeId },
      orderBy: { horodatage: 'desc' },
      take: limit,
    });
  },
};
