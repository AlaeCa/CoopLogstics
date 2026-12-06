import { Router } from 'express';
import { GESTIONNAIRES, ROLES } from '../../auth/roles';
import { requireRole } from '../../middlewares/auth';
import { uploadProofFiles } from '../../middlewares/upload';
import * as controller from './proof.controller';

export const proofRouter = Router({ mergeParams: true });

proofRouter.post(
  '/',
  requireRole(ROLES.CHAUFFEUR, ...GESTIONNAIRES),
  uploadProofFiles,
  controller.addProof,
);
proofRouter.get('/', controller.listProofs);
