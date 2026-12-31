import { Redirect, Stack } from 'expo-router';
import { useAuth } from '../../auth/AuthProvider';
import { profilesFor } from '../../domain/session';

export default function Layout() {
  const { status, roles } = useAuth();
  if (status !== 'signedIn' || !profilesFor(roles).includes('member')) return <Redirect href="/" />;
  return (
    <Stack>
      <Stack.Screen name="index" options={{ title: "Mes commandes" }} />
      <Stack.Screen name="order/[id]" options={{ title: "Commande" }} />
      <Stack.Screen name="order/claim" options={{ title: "Nouvelle réclamation" }} />
      <Stack.Screen name="claims" options={{ title: "Réclamations" }} />
      <Stack.Screen name="notifications" options={{ title: "Notifications" }} />
    </Stack>
  );
}
