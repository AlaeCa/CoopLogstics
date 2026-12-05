import { randomUUID } from 'node:crypto';
import { EXCHANGE } from './events';
import { getChannel } from './rabbitmq';

export function publishEvent(routingKey: string, payload: Record<string, unknown>): void {
  const message = {
    eventId: randomUUID(),
    occurredAt: new Date().toISOString(),
    ...payload,
  };

  getChannel().publish(EXCHANGE, routingKey, Buffer.from(JSON.stringify(message)), {
    contentType: 'application/json',
    persistent: true,
    messageId: message.eventId,
  });
}
