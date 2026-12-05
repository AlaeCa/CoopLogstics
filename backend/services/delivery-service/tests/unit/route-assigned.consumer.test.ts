import { handleRouteAssigned } from '../../src/modules/deliveries/route-assigned.consumer';
import { deliveryRepository } from '../../src/modules/deliveries/delivery.repository';

jest.mock('../../src/modules/deliveries/delivery.repository', () => ({
  deliveryRepository: { createManyForTournee: jest.fn() },
}));

jest.mock('../../src/messaging/publisher', () => ({
  publishEvent: jest.fn(),
}));

const repo = jest.mocked(deliveryRepository);

function toBuffer(value: unknown): Buffer {
  return Buffer.from(JSON.stringify(value));
}

describe('handleRouteAssigned', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('crée une livraison par commande de la tournée', async () => {
    repo.createManyForTournee.mockResolvedValue({ count: 2 });

    const created = await handleRouteAssigned(
      toBuffer({ eventId: 'evt-1', tourneeId: 7, commandeIds: [100, 101] }),
    );

    expect(created).toBe(2);
    expect(repo.createManyForTournee).toHaveBeenCalledWith(7n, [100n, 101n]);
  });

  it('rejette un message sans commande', async () => {
    await expect(
      handleRouteAssigned(toBuffer({ eventId: 'evt-2', tourneeId: 7, commandeIds: [] })),
    ).rejects.toThrow();

    expect(repo.createManyForTournee).not.toHaveBeenCalled();
  });

  it('rejette un JSON invalide', async () => {
    await expect(handleRouteAssigned(Buffer.from('{pas du json'))).rejects.toThrow(SyntaxError);
  });
});
