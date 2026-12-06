import type { PositionGps } from '@prisma/client';

export interface PositionDto {
  tourneeId: string;
  latitude: number;
  longitude: number;
  horodatage: string;
}

export function toPositionDto(position: PositionGps): PositionDto {
  return {
    tourneeId: position.tourneeId.toString(),
    latitude: position.latitude,
    longitude: position.longitude,
    horodatage: position.horodatage.toISOString(),
  };
}
