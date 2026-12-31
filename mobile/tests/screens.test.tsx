import { fireEvent, render, screen, waitFor } from '@testing-library/react-native';
import { AuthTestProvider } from '../src/auth/AuthProvider';
import DriverHome from '../src/app/driver/index';
import DeliveryScreen from '../src/app/driver/delivery/[id]';
import MemberHome from '../src/app/member/index';

// Pas de manifeste Expo sous Jest
jest.mock('expo-auth-session', () => ({ makeRedirectUri: () => 'cooplogistics://auth' }));

jest.mock('expo-router', () => {
  const { useEffect } = require('react');
  return {
    router: { push: jest.fn(), back: jest.fn() },
    useFocusEffect: (effect: () => void) => useEffect(effect, [effect]),
    useLocalSearchParams: () => ({ id: '1' }),
  };
});

const delivery = {
  id: 1,
  commandeId: '100',
  tourneeId: '7',
  statut: 'EN_ATTENTE',
  dateLivraison: null,
  destination: { libelle: 'Dépôt Atlas', ville: 'Meknès', latitude: 33.8, longitude: -5.5, contact: null },
};

const api = {
  deliveries: jest.fn(async () => [delivery]),
  delivery: jest.fn(async () => delivery),
  incidents: jest.fn(async () => []),
  setStatus: jest.fn(async () => delivery),
  me: jest.fn(async () => ({ cooperativeId: 3 })),
  orders: jest.fn(async () => ({
    content: [{ id: 5, reference: 'CMD-5', statut: 'EN_COURS', poidsTotal: 12, dateCreation: '2026-12-01T10:00:00' }],
    page: 0,
    totalPages: 1,
  })),
};

const show = (ui: React.ReactElement) =>
  render(
    <AuthTestProvider
      value={{ status: 'signedIn', roles: [], error: null, canSignIn: true, signIn: jest.fn(), signOut: jest.fn(), api: api as never }}
    >
      {ui}
    </AuthTestProvider>,
  );

test('accueil chauffeur : affiche ses livraisons', async () => {
  await show(<DriverHome />);
  expect(await screen.findByText('Dépôt Atlas')).toBeTruthy();
  expect(screen.getByText('Tournée 7 · En attente')).toBeTruthy();
});

test('détail : démarrer une livraison appelle l’API', async () => {
  await show(<DeliveryScreen />);
  await fireEvent.press(await screen.findByText('Démarrer la livraison'));
  await waitFor(() => expect(api.setStatus).toHaveBeenCalledWith(1, 'EN_COURS'));
});

test('membre : liste les commandes de sa coopérative', async () => {
  await show(<MemberHome />);
  expect(await screen.findByText('CMD-5')).toBeTruthy();
  expect(api.orders).toHaveBeenCalledWith(3, 0);
});
