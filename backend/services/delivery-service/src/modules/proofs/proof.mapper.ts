import type { PreuveLivraison } from '@prisma/client';
import { getDownloadUrl } from '../../storage/s3';

export async function toProofDto(preuve: PreuveLivraison) {
  return {
    id: preuve.id,
    livraisonId: preuve.livraisonId,
    photoUrl: preuve.photoUrl ? await getDownloadUrl(preuve.photoUrl) : null,
    signatureUrl: preuve.signatureUrl ? await getDownloadUrl(preuve.signatureUrl) : null,
    latitude: preuve.latitude,
    longitude: preuve.longitude,
    dateValidation: preuve.dateValidation,
  };
}
