import { router } from 'expo-router';
import { useState } from 'react';
import { Switch } from 'react-native';
import { useAuth } from '../../auth/AuthProvider';
import { activeTournees, sortForDriver, STATUS_LABELS } from '../../domain/deliveries';
import { useGpsSharing } from '../../hooks/useGpsSharing';
import { useResource } from '../../hooks/useResource';
import { Body, Button, Card, Muted, Row, Screen, Title } from '../../ui';

export default function DriverHome() {
  const { api, signOut } = useAuth();
  const { data, error, loading, reload } = useResource(api.deliveries);
  const [sharing, setSharing] = useState(false);
  const tournees = activeTournees(data ?? []);
  const gps = useGpsSharing(sharing, tournees);

  return (
    <Screen loading={loading} error={error} onRefresh={reload}>
      <Card>
        <Row>
          <Switch value={sharing} onValueChange={setSharing} accessibilityLabel="Partager ma position" />
          <Body>Partager ma position</Body>
        </Row>
        <Muted>
          {sharing && tournees.length === 0
            ? 'Démarrez une livraison pour envoyer votre position.'
            : (gps ?? 'Uniquement quand cet écran reste ouvert dans l’application.')}
        </Muted>
      </Card>

      {data?.length === 0 && <Muted>Aucune livraison ne vous est affectée.</Muted>}
      {sortForDriver(data ?? []).map((d) => (
        <Card key={d.id} onPress={() => router.push(`/driver/delivery/${d.id}`)}>
          <Title>{d.destination?.libelle ?? `Commande n°${d.commandeId}`}</Title>
          {d.destination?.ville && <Body>{d.destination.ville}</Body>}
          <Muted>
            Tournée {d.tourneeId} · {STATUS_LABELS[d.statut]}
          </Muted>
        </Card>
      ))}

      <Button title="Notifications" variant="secondary" onPress={() => router.push('/driver/notifications')} />
      <Button title="Se déconnecter" variant="secondary" onPress={signOut} />
    </Screen>
  );
}
