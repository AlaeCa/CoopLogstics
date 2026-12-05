import { connect, type Channel } from 'amqplib';
import { env } from '../config/env';
import {
  DEAD_LETTER_EXCHANGE,
  EXCHANGE,
  ROUTE_ASSIGNED_DLQ,
  ROUTE_ASSIGNED_QUEUE,
  ROUTING_KEYS,
} from './events';

type Connection = Awaited<ReturnType<typeof connect>>;

let connection: Connection | null = null;
let channel: Channel | null = null;

async function connectRabbitMQ(): Promise<Channel> {
  const conn = await connect(env.rabbitmqUrl);
  const ch = await conn.createChannel();

  await ch.assertExchange(EXCHANGE, 'topic', { durable: true });
  await ch.assertExchange(DEAD_LETTER_EXCHANGE, 'topic', { durable: true });

  await ch.assertQueue(ROUTE_ASSIGNED_DLQ, { durable: true });
  await ch.bindQueue(ROUTE_ASSIGNED_DLQ, DEAD_LETTER_EXCHANGE, ROUTING_KEYS.ROUTE_ASSIGNED);

  await ch.assertQueue(ROUTE_ASSIGNED_QUEUE, {
    durable: true,
    deadLetterExchange: DEAD_LETTER_EXCHANGE,
  });
  await ch.bindQueue(ROUTE_ASSIGNED_QUEUE, EXCHANGE, ROUTING_KEYS.ROUTE_ASSIGNED);

  await ch.prefetch(10);

  connection = conn;
  channel = ch;
  return ch;
}

export async function connectWithRetry(retries = 10, delayMs = 3000): Promise<Channel> {
  for (let attempt = 1; ; attempt++) {
    try {
      return await connectRabbitMQ();
    } catch (err) {
      if (attempt >= retries) throw err;
      console.warn(
        `RabbitMQ indisponible (tentative ${attempt}/${retries}), nouvel essai dans ${delayMs / 1000} s`,
      );
      await new Promise((resolve) => setTimeout(resolve, delayMs));
    }
  }
}

export function getChannel(): Channel {
  if (!channel) {
    throw new Error('RabbitMQ n’est pas connecté');
  }
  return channel;
}

export async function closeRabbitMQ(): Promise<void> {
  await channel?.close();
  await connection?.close();
}
