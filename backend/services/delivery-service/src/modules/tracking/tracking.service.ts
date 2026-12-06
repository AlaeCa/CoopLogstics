import { emitToTournee } from '../../realtime/io';
import { positionCache } from './tracking.cache';
import { toPositionDto, type PositionDto } from './tracking.mapper';
import { trackingRepository, type NewPosition } from './tracking.repository';

export const GPS_POSITION_EVENT = 'gps:position';

export async function recordPosition(input: NewPosition): Promise<PositionDto> {
  const saved = await trackingRepository.create(input);
  const dto = toPositionDto(saved);

  await positionCache.save(dto);
  emitToTournee(dto.tourneeId, GPS_POSITION_EVENT, dto);

  return dto;
}

export async function getLastPosition(tourneeId: bigint): Promise<PositionDto | null> {
  const cached = await positionCache.get(tourneeId);
  if (cached) {
    return cached;
  }

  const last = await trackingRepository.findLastByTournee(tourneeId);
  if (!last) {
    return null;
  }

  const dto = toPositionDto(last);
  await positionCache.save(dto);
  return dto;
}

export async function getHistory(tourneeId: bigint, limit: number): Promise<PositionDto[]> {
  const positions = await trackingRepository.findHistory(tourneeId, limit);
  return positions.map(toPositionDto);
}
