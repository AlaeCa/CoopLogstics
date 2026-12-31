import { Redirect, router } from 'expo-router';
import { useAuth } from '../auth/AuthProvider';
import { profilesFor } from '../domain/session';
import { Body, Button, Muted, Screen, Title } from '../ui';

export default function Home() {
  const { status, roles, error, canSignIn, signIn, signOut } = useAuth();

  if (status !== 'signedIn') {
    return (
      <Screen loading={status === 'loading'} error={error}>
        <Title>CoopLogistics</Title>
        <Body>Transport mutualisé entre coopératives.</Body>
        {status === 'signedOut' && (
          <>
            <Button title="Se connecter" onPress={signIn} disabled={!canSignIn} />
            {!canSignIn && <Muted>Connexion au serveur d’identité…</Muted>}
          </>
        )}
      </Screen>
    );
  }

  const profiles = profilesFor(roles);
  if (profiles.length === 1) return <Redirect href={`/${profiles[0]}`} />;

  return (
    <Screen>
      {profiles.length === 0 ? (
        <Body>Ce compte n’a pas accès à l’application mobile.</Body>
      ) : (
        <>
          <Button title="Espace chauffeur" onPress={() => router.push('/driver')} />
          <Button title="Espace coopérative" onPress={() => router.push('/member')} />
        </>
      )}
      <Button title="Se déconnecter" variant="secondary" onPress={signOut} />
    </Screen>
  );
}
