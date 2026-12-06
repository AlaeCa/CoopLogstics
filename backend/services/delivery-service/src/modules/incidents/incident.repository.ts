import type { Prisma, StatutIncident } from '@prisma/client';
import { prisma } from '../../db/prisma';
import type { ListIncidentsQuery } from './incident.schemas';

export const incidentRepository = {
  async create(data: Prisma.IncidentUncheckedCreateInput) {
    return prisma.incident.create({ data });
  },

  async findById(id: number) {
    return prisma.incident.findUnique({ where: { id } });
  },

  async findByLivraison(livraisonId: number) {
    return prisma.incident.findMany({
      where: { livraisonId },
      orderBy: { dateSignalement: 'desc' },
    });
  },

  async findMany(query: ListIncidentsQuery) {
    return prisma.incident.findMany({
      where: { statut: query.statut, type: query.type },
      orderBy: { dateSignalement: 'desc' },
    });
  },

  async updateStatus(id: number, statut: StatutIncident) {
    return prisma.incident.update({ where: { id }, data: { statut } });
  },
};
