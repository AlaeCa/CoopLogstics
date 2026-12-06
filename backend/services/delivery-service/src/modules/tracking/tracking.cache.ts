import { redis } from '../../cache/redis';
import type { PositionDto } from './tracking.mapper';

const TTL_SECONDS = 60 * 60;

function key(tourneeId: bigint | string): string {
  return `delivery:tournee:${tourneeId}:position`;
}

export const positionCache = {
  async save(position: PositionDto): Promise<void> {
    await redis.set(key(position.tourneeId), JSON.stringify(position), 'EX', TTL_SECONDS);
  },

  async get(tourneeId: bigint): Promise<PositionDto | null> {
    const raw = await redis.get(key(tourneeId));
    return raw ? (JSON.parse(raw) as PositionDto) : null;
  },
};
