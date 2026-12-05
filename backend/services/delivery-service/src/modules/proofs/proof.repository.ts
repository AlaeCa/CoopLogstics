import type { Prisma } from '@prisma/client';
import { prisma } from '../../db/prisma';

export const proofRepository = {
  async create(data: Prisma.PreuveLivraisonUncheckedCreateInput) {
    return prisma.preuveLivraison.create({ data });
  },

  async findByLivraison(livraisonId: number) {
    return prisma.preuveLivraison.findMany({
      where: { livraisonId },
      orderBy: { dateValidation: 'desc' },
    });
  },
};
