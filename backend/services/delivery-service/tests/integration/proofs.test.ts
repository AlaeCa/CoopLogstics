import { apiAs, type Api } from '../helpers/auth';
import { createApp } from '../../src/app';
import { deliveryRepository } from '../../src/modules/deliveries/delivery.repository';
import { proofRepository } from '../../src/modules/proofs/proof.repository';
import { uploadFile, getDownloadUrl } from '../../src/storage/s3';

jest.mock('../../src/modules/deliveries/delivery.repository', () => ({
  deliveryRepository: {
    create: jest.fn(),
    findById: jest.fn(),
    findMany: jest.fn(),
    updateStatus: jest.fn(),
    createManyForTournee: jest.fn(),
  },
}));

jest.mock('../../src/modules/proofs/proof.repository', () => ({
  proofRepository: { create: jest.fn(), findByLivraison: jest.fn() },
}));

jest.mock('../../src/storage/s3', () => ({
  uploadFile: jest.fn(),
  getDownloadUrl: jest.fn(),
  ensureBucket: jest.fn(),
}));

jest.mock('../../src/messaging/publisher', () => ({
  publishEvent: jest.fn(),
}));

const deliveries = jest.mocked(deliveryRepository);
const proofs = jest.mocked(proofRepository);
const upload = jest.mocked(uploadFile);
const signUrl = jest.mocked(getDownloadUrl);

const livraisonEnCours = {
  id: 1,
  commandeId: 100n,
  tourneeId: 7n,
  statut: 'EN_COURS' as const,
  dateLivraison: null,
  dateCreation: new Date('2026-12-05T10:00:00.000Z'),
  dateMaj: new Date('2026-12-05T10:00:00.000Z'),
  chauffeurId: null,
  destinationLibelle: null,
  destinationVille: null,
  destinationLatitude: null,
  destinationLongitude: null,
  destinationContact: null,
};

const preuve = {
  id: 10,
  livraisonId: 1,
  photoUrl: 'livraisons/1/photo-abc.jpg',
  signatureUrl: null,
  latitude: 33.57,
  longitude: -7.59,
  dateValidation: new Date('2026-12-05T11:00:00.000Z'),
};

const fakeJpeg = Buffer.from('fausse image');

describe('POST /deliveries/:id/proofs', () => {
  const app = createApp();
  let api: Api;

  beforeAll(async () => {
    api = await apiAs(app, 'PLATEFORME_ADMIN');
  });

  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('enregistre la preuve, stocke la photo et passe la livraison à LIVREE', async () => {
    deliveries.findById.mockResolvedValue(livraisonEnCours);
    deliveries.updateStatus.mockResolvedValue({
      ...livraisonEnCours,
      statut: 'LIVREE',
      dateLivraison: new Date(),
    });
    proofs.create.mockResolvedValue(preuve);
    signUrl.mockResolvedValue('http://minio/lien-signe');

    const res = await api
      .post('/deliveries/1/proofs')
      .field('latitude', '33.57')
      .field('longitude', '-7.59')
      .attach('photo', fakeJpeg, { filename: 'colis.jpg', contentType: 'image/jpeg' });

    expect(res.status).toBe(201);
    expect(res.body).toMatchObject({
      id: 10,
      photoUrl: 'http://minio/lien-signe',
      signatureUrl: null,
    });
    expect(upload).toHaveBeenCalledWith(
      expect.stringMatching(/^livraisons\/1\/photo-.+\.jpg$/),
      expect.any(Buffer),
      'image/jpeg',
    );
    expect(deliveries.updateStatus).toHaveBeenCalledWith(1, 'LIVREE', expect.any(Date));
  });

  it('répond 400 sans photo ni signature', async () => {
    const res = await api
      .post('/deliveries/1/proofs')
      .field('latitude', '33.57')
      .field('longitude', '-7.59');

    expect(res.status).toBe(400);
    expect(res.body.code).toBe('PROOF_FILE_REQUIRED');
    expect(upload).not.toHaveBeenCalled();
  });

  it('répond 409 si la livraison n’est pas EN_COURS', async () => {
    deliveries.findById.mockResolvedValue({ ...livraisonEnCours, statut: 'EN_ATTENTE' });

    const res = await api
      .post('/deliveries/1/proofs')
      .field('latitude', '33.57')
      .field('longitude', '-7.59')
      .attach('photo', fakeJpeg, { filename: 'colis.jpg', contentType: 'image/jpeg' });

    expect(res.status).toBe(409);
    expect(res.body.code).toBe('DELIVERY_NOT_IN_PROGRESS');
    expect(upload).not.toHaveBeenCalled();
  });

  it('refuse un fichier qui n’est pas une image', async () => {
    const res = await api
      .post('/deliveries/1/proofs')
      .field('latitude', '33.57')
      .field('longitude', '-7.59')
      .attach('photo', Buffer.from('texte'), { filename: 'virus.txt', contentType: 'text/plain' });

    expect(res.status).toBe(400);
    expect(res.body.code).toBe('INVALID_FILE_TYPE');
  });

  it('refuse une latitude impossible', async () => {
    const res = await api
      .post('/deliveries/1/proofs')
      .field('latitude', '200')
      .field('longitude', '-7.59')
      .attach('photo', fakeJpeg, { filename: 'colis.jpg', contentType: 'image/jpeg' });

    expect(res.status).toBe(400);
    expect(res.body.code).toBe('VALIDATION_ERROR');
  });
});
