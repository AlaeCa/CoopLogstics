import { randomUUID } from 'node:crypto';
import { AppError } from '../../errors/app-error';
import { uploadFile } from '../../storage/s3';
import { getDeliveryById, updateDeliveryStatus } from '../deliveries/delivery.service';
import { proofRepository } from './proof.repository';

export interface UploadedFile {
  buffer: Buffer;
  mimetype: string;
}

export interface AddProofInput {
  latitude: number;
  longitude: number;
  photo?: UploadedFile;
  signature?: UploadedFile;
}

const EXTENSIONS: Record<string, string> = {
  'image/jpeg': 'jpg',
  'image/png': 'png',
  'image/webp': 'webp',
};

async function storeFile(livraisonId: number, kind: 'photo' | 'signature', file?: UploadedFile) {
  if (!file) return null;

  const key = `livraisons/${livraisonId}/${kind}-${randomUUID()}.${EXTENSIONS[file.mimetype]}`;
  await uploadFile(key, file.buffer, file.mimetype);
  return key;
}

export async function addProof(livraisonId: number, input: AddProofInput) {
  if (!input.photo && !input.signature) {
    throw new AppError(400, 'PROOF_FILE_REQUIRED', 'Une photo ou une signature est obligatoire');
  }

  const livraison = await getDeliveryById(livraisonId);
  if (livraison.statut !== 'EN_COURS') {
    throw new AppError(
      409,
      'DELIVERY_NOT_IN_PROGRESS',
      `Preuve impossible : la livraison est ${livraison.statut}`,
    );
  }

  const [photoKey, signatureKey] = await Promise.all([
    storeFile(livraisonId, 'photo', input.photo),
    storeFile(livraisonId, 'signature', input.signature),
  ]);

  const preuve = await proofRepository.create({
    livraisonId,
    photoUrl: photoKey,
    signatureUrl: signatureKey,
    latitude: input.latitude,
    longitude: input.longitude,
  });

  await updateDeliveryStatus(livraisonId, 'LIVREE');

  return preuve;
}

export async function listProofs(livraisonId: number) {
  await getDeliveryById(livraisonId);
  return proofRepository.findByLivraison(livraisonId);
}
