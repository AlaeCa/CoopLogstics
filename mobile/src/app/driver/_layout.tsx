import { Redirect, Stack } from 'expo-router';
import { useAuth } from '../../auth/AuthProvider';
import { profilesFor } from '../../domain/session';

export default function Layout() {
  const { status, roles } = useAuth();
  if (status !== 'signedIn' || !profilesFor(roles).includes('driver')) return <Redirect href="/" />;
  return (
    <Stack>
      <Stack.Screen name="index" options={{ title: "Mes livraisons" }} />
      <Stack.Screen name="delivery/[id]" options={{ title: "Livraison" }} />
      <Stack.Screen name="delivery/proof" options={{ title: "Preuve de livraison" }} />
      <Stack.Screen name="delivery/incident" options={{ title: "Signaler un incident" }} />
      <Stack.Screen name="notifications" options={{ title: "Notifications" }} />
    </Stack>
  );
}
