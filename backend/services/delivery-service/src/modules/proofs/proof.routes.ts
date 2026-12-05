import { Router } from 'express';
import { uploadProofFiles } from '../../middlewares/upload';
import * as controller from './proof.controller';

export const proofRouter = Router({ mergeParams: true });

proofRouter.post('/', uploadProofFiles, controller.addProof);
proofRouter.get('/', controller.listProofs);
