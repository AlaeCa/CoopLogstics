export const EXCHANGE = 'cooplogistics.events';
export const DEAD_LETTER_EXCHANGE = 'cooplogistics.dlx';

export const ROUTE_ASSIGNED_QUEUE = 'delivery-service.route-assigned';
export const ROUTE_ASSIGNED_DLQ = 'delivery-service.route-assigned.dlq';

export const ROUTING_KEYS = {
  ROUTE_ASSIGNED: 'route.assigned',
  DELIVERY_STATUS_CHANGED: 'delivery.status.changed',
  DELIVERY_COMPLETED: 'delivery.completed',
  DELIVERY_INCIDENT_REPORTED: 'delivery.incident.reported',
  DELIVERY_INCIDENT_RESOLVED: 'delivery.incident.resolved',
} as const;
