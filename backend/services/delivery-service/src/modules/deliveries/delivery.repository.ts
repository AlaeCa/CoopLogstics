import type { Prisma, StatutLivraison } from '@prisma/client';
import { prisma } from '../../db/prisma';

export const deliveryRepository = {
  async create(data: Prisma.LivraisonCreateInput) {
    return prisma.livraison.create({ data });
  },

  async findById(id: number) {
    return prisma.livraison.findUnique({ where: { id } });
  },

  async findMany(where: Prisma.LivraisonWhereInput) {
    return prisma.livraison.findMany({ where, orderBy: { dateCreation: 'desc' } });
  },

  async updateStatus(id: number, statut: StatutLivraison, dateLivraison: Date | null) {
    return prisma.livraison.update({ where: { id }, data: { statut, dateLivraison } });
  },

  async createManyForTournee(tourneeId: bigint, commandeIds: bigint[]) {
    return prisma.livraison.createMany({
      data: commandeIds.map((commandeId) => ({ commandeId, tourneeId })),
      skipDuplicates: true,
    });
  },
};
