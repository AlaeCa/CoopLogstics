import type { StatutIncident, StatutLivraison } from '@prisma/client';
import { AppError } from '../../errors/app-error';
import { ROUTING_KEYS } from '../../messaging/events';
import { publishEvent } from '../../messaging/publisher';
import { emitToTournee } from '../../realtime/io';
import { getDeliveryById } from '../deliveries/delivery.service';
import { notify } from '../notifications/notification.service';
import { incidentRepository } from './incident.repository';
import type { CreateIncidentInput, ListIncidentsQuery } from './incident.schemas';
import { canTransitionIncident } from './incident.transitions';

const STATUTS_OUVERTS: StatutLivraison[] = ['EN_ATTENTE', 'EN_COURS'];

export const INCIDENT_REPORTED_EVENT = 'incident:reported';

export async function reportIncident(
  livraisonId: number,
  input: CreateIncidentInput,
  signalePar: string,
) {
  const livraison = await getDeliveryById(livraisonId);

  if (!STATUTS_OUVERTS.includes(livraison.statut)) {
    throw new AppError(
      409,
      'DELIVERY_CLOSED',
      `Incident impossible : la livraison est ${livraison.statut}`,
    );
  }

  const incident = await incidentRepository.create({
    livraisonId,
    type: input.type,
    description: input.description,
    signalePar,
  });

  const tourneeId = livraison.tourneeId.toString();

  publishEvent(ROUTING_KEYS.DELIVERY_INCIDENT_REPORTED, {
    incidentId: incident.id,
    livraisonId,
    commandeId: livraison.commandeId.toString(),
    tourneeId,
    type: incident.type,
  });

  emitToTournee(tourneeId, INCIDENT_REPORTED_EVENT, incident);

  return incident;
}

export async function listIncidentsForDelivery(livraisonId: number) {
  await getDeliveryById(livraisonId);
  return incidentRepository.findByLivraison(livraisonId);
}

export async function listIncidents(query: ListIncidentsQuery) {
  return incidentRepository.findMany(query);
}

export async function getIncidentById(id: number) {
  const incident = await incidentRepository.findById(id);
  if (!incident) {
    throw new AppError(404, 'INCIDENT_NOT_FOUND', `Incident ${id} introuvable`);
  }
  return incident;
}

export async function updateIncidentStatus(id: number, statut: StatutIncident) {
  const incident = await getIncidentById(id);

  if (!canTransitionIncident(incident.statut, statut)) {
    throw new AppError(
      409,
      'INVALID_STATUS_TRANSITION',
      `Transition ${incident.statut} → ${statut} interdite`,
    );
  }

  const updated = await incidentRepository.updateStatus(id, statut);

  if (updated.statut === 'RESOLU') {
    publishEvent(ROUTING_KEYS.DELIVERY_INCIDENT_RESOLVED, {
      incidentId: updated.id,
      livraisonId: updated.livraisonId,
      type: updated.type,
    });
  }

  if (updated.signalePar) {
    await notifyReporter(updated.signalePar, updated.id, updated.statut);
  }

  return updated;
}

async function notifyReporter(utilisateurId: string, incidentId: number, statut: StatutIncident) {
  try {
    await notify({
      utilisateurId,
      type: 'INCIDENT',
      message: `Votre incident n°${incidentId} est maintenant ${statut}`,
    });
  } catch (err) {
    console.error(`Notification de l'incident ${incidentId} impossible :`, err);
  }
}
