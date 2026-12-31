import { toDestinationColumns } from './delivery.destination';
import { chauffeurIdSchema, destinationSchema } from './delivery.schemas';
import type { Channel, ConsumeMessage } from 'amqplib';
import { z } from 'zod';
import { ROUTE_ASSIGNED_QUEUE } from '../../messaging/events';
import { createDeliveriesForTournee } from './delivery.service';

export const routeAssignedSchema = z.object({
  eventId: z.string().min(1),
  tourneeId: z.coerce.bigint().positive(),
  commandeIds: z.array(z.coerce.bigint().positive()).min(1),
  chauffeurId: chauffeurIdSchema.optional(),
  destinations: z
    .array(destinationSchema.extend({ commandeId: z.coerce.bigint().positive() }))
    .optional(),
});

export async function handleRouteAssigned(content: Buffer): Promise<number> {
  const event = routeAssignedSchema.parse(JSON.parse(content.toString()));
  const { chauffeurId, destinations } = event;
  const assignment =
    chauffeurId || destinations
      ? {
          chauffeurId,
          destinations: new Map(destinations?.map((d) => [d.commandeId, toDestinationColumns(d)])),
        }
      : undefined;
  return createDeliveriesForTournee(
    event.tourneeId,
    event.commandeIds,
    ...(assignment ? [assignment] : []),
  );
}

export async function startRouteAssignedConsumer(channel: Channel): Promise<void> {
  await channel.consume(ROUTE_ASSIGNED_QUEUE, async (msg: ConsumeMessage | null) => {
    if (!msg) return;

    try {
      const created = await handleRouteAssigned(msg.content);
      console.log(`RouteAssigned traité : ${created} livraison(s) créée(s)`);
      channel.ack(msg);
    } catch (err) {
      console.error('RouteAssigned rejeté :', err);
      channel.nack(msg, false, false);
    }
  });
}
