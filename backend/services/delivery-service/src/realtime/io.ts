import type { Server } from 'socket.io';

let io: Server | undefined;

export function setIo(server: Server | undefined): void {
  io = server;
}

export function tourneeRoom(tourneeId: string): string {
  return `tournee:${tourneeId}`;
}

export function userRoom(utilisateurId: string): string {
  return `user:${utilisateurId}`;
}

export function emitToTournee(tourneeId: string, event: string, payload: unknown): void {
  io?.to(tourneeRoom(tourneeId)).emit(event, payload);
}

export function emitToUser(utilisateurId: string, event: string, payload: unknown): void {
  io?.to(userRoom(utilisateurId)).emit(event, payload);
}

export async function isUserOnline(utilisateurId: string): Promise<boolean> {
  if (!io) return false;
  const sockets = await io.in(userRoom(utilisateurId)).fetchSockets();
  return sockets.length > 0;
}
