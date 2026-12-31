import { currentUser } from '../../middlewares/auth';
import { getAccessibleDelivery } from '../deliveries/delivery.access';
import type { Request, Response } from 'express';
import { deliveryIdSchema } from '../deliveries/delivery.schemas';
import { toProofDto } from './proof.mapper';
import { proofBodySchema } from './proof.schemas';
import * as service from './proof.service';
import type { UploadedFile } from './proof.service';

type ProofFiles = Record<string, UploadedFile[] | undefined>;

export async function addProof(req: Request, res: Response) {
  const { id } = deliveryIdSchema.parse(req.params);
  const { latitude, longitude } = proofBodySchema.parse(req.body);
  const files = req.files as ProofFiles | undefined;

  await getAccessibleDelivery(id, currentUser(req));
  const preuve = await service.addProof(id, {
    latitude,
    longitude,
    photo: files?.photo?.[0],
    signature: files?.signature?.[0],
  });

  res.status(201).json(await toProofDto(preuve));
}

export async function listProofs(req: Request, res: Response) {
  const { id } = deliveryIdSchema.parse(req.params);
  await getAccessibleDelivery(id, currentUser(req));
  const preuves = await service.listProofs(id);
  res.json(await Promise.all(preuves.map(toProofDto)));
}
