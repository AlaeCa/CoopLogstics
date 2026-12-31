import type { createHttp } from './http';
import type {
  Claim,
  Delivery,
  DeliveryStatus,
  Incident,
  IncidentType,
  Notification,
  Order,
  OrderSummary,
  OrderTracking,
  Page,
} from './types';

export function createApi(http: ReturnType<typeof createHttp>) {
  return {
    deliveries: () => http<Delivery[]>('GET', '/deliveries'),
    delivery: (id: number) => http<Delivery>('GET', `/deliveries/${id}`),
    setStatus: (id: number, statut: DeliveryStatus) =>
      http<Delivery>('PATCH', `/deliveries/${id}/status`, { statut }),
    incidents: (id: number) => http<Incident[]>('GET', `/deliveries/${id}/incidents`),
    reportIncident: (id: number, type: IncidentType, description?: string) =>
      http<Incident>('POST', `/deliveries/${id}/incidents`, { type, description }),
    sendProof: (id: number, form: FormData) => http('POST', `/deliveries/${id}/proofs`, form),
    sendPosition: (tourneeId: string, latitude: number, longitude: number) =>
      http('POST', `/tracking/tournees/${tourneeId}/positions`, { latitude, longitude }),
    notifications: () => http<Notification[]>('GET', '/notifications/me'),

    me: () => http<{ cooperativeId: number }>('GET', '/api/me'),
    orders: (coop: number, page: number) =>
      http<Page<OrderSummary>>('GET', `/api/commandes?cooperativeId=${coop}&page=${page}`),
    order: (coop: number, id: number) =>
      http<Order>('GET', `/api/commandes/${id}?cooperativeId=${coop}`),
    tracking: (id: number) => http<OrderTracking>('GET', `/api/commandes/${id}/suivi`),
    claims: (page: number) => http<Page<Claim>>('GET', `/api/reclamations?page=${page}`),
    openClaim: (commandeId: number, type: string, description: string) =>
      http<Claim>('POST', '/api/reclamations', { commandeId, type, description }),
  };
}
export type Api = ReturnType<typeof createApi>;
