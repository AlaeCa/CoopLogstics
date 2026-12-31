import type { Prisma, StatutLivraison } from '@prisma/client';
import { prisma } from '../../db/prisma';

export interface TourneeAssignment {
  chauffeurId?: string;
  destinations?: Map<bigint, Prisma.LivraisonUpdateInput>;
}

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

  async assign(id: number, data: Prisma.LivraisonUpdateInput) {
    return prisma.livraison.update({ where: { id }, data });
  },

  async countForDriver(tourneeId: bigint, chauffeurId: string) {
    return prisma.livraison.count({ where: { tourneeId, chauffeurId } });
  },

  async createManyForTournee(
    tourneeId: bigint,
    commandeIds: bigint[],
    assignment?: TourneeAssignment,
  ) {
    return prisma.livraison.createMany({
      data: commandeIds.map((commandeId) => ({
        ...(assignment?.destinations?.get(commandeId) as Prisma.LivraisonCreateManyInput),
        commandeId,
        tourneeId,
        chauffeurId: assignment?.chauffeurId,
      })),
      skipDuplicates: true,
    });
  },
};
