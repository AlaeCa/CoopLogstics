import type { ErrorRequestHandler } from 'express';
import { ZodError, z } from 'zod';
import { AppError } from '../errors/app-error';
import { Prisma } from '@prisma/client';
import multer from 'multer';

export const errorHandler: ErrorRequestHandler = (err, _req, res, _next) => {
  if (err instanceof AppError) {
    res.status(err.statusCode).json({ code: err.code, message: err.message });
    return;
  }

  if (err instanceof ZodError) {
    res.status(400).json({
      code: 'VALIDATION_ERROR',
      message: 'Données invalides',
      details: z.flattenError(err).fieldErrors,
    });
    return;
  }

  if (err instanceof multer.MulterError) {
    res.status(400).json({ code: 'UPLOAD_ERROR', message: err.message });
    return;
  }

  if (err instanceof Prisma.PrismaClientKnownRequestError && err.code === 'P2002') {
    res.status(409).json({
      code: 'DELIVERY_ALREADY_EXISTS',
      message: 'Une livraison existe déjà pour cette commande dans cette tournée',
    });
    return;
  }

  if (err?.type === 'entity.parse.failed') {
    res
      .status(400)
      .json({ code: 'INVALID_JSON', message: 'Le corps de la requête n’est pas un JSON valide' });
    return;
  }

  console.error(err);
  res.status(500).json({ code: 'INTERNAL_ERROR', message: 'Erreur interne du serveur' });
};
