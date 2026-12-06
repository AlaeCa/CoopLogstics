import type { Server } from 'socket.io';

let io: Server | undefined;

export function setIo(server: Server | undefined): void {
  io = server;
}

export function tourneeRoom(tourneeId: string): string {
  return `tournee:${tourneeId}`;
}

export function emitToTournee(tourneeId: string, event: string, payload: unknown): void {
  io?.to(tourneeRoom(tourneeId)).emit(event, payload);
}
