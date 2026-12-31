import { router, useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { Alert, Linking } from 'react-native';
import type { DeliveryStatus } from '../../../api/types';
import { INCIDENT_TYPES } from '../../../api/types';
import { useAuth } from '../../../auth/AuthProvider';
import { directionsUrl, isOpen, STATUS_LABELS } from '../../../domain/deliveries';
import { useResource } from '../../../hooks/useResource';
import { Body, Button, Card, Muted, Screen, Title } from '../../../ui';

export default function DeliveryScreen() {
  const id = Number(useLocalSearchParams<{ id: string }>().id);
  const { api } = useAuth();
  const { data, error, loading, reload } = useResource(
    async () => ({ delivery: await api.delivery(id), incidents: await api.incidents(id) }),
    [id],
  );
  const [busy, setBusy] = useState(false);
  const delivery = data?.delivery;

  async function setStatus(statut: DeliveryStatus) {
    setBusy(true);
    try {
      await api.setStatus(id, statut);
    } catch (e) {
      Alert.alert('Action impossible', (e as Error).message);
    } finally {
      await reload();
      setBusy(false);
    }
  }

  const confirmFailure = () =>
    Alert.alert('Déclarer un échec ?', 'Cette action est définitive.', [
      { text: 'Annuler', style: 'cancel' },
      { text: 'Déclarer', style: 'destructive', onPress: () => void setStatus('ECHEC') },
    ]);

  const route = delivery ? directionsUrl(delivery) : null;

  return (
    <Screen loading={loading} error={error} onRefresh={reload}>
      {delivery && (
        <>
          <Card>
            <Title>{delivery.destination?.libelle ?? `Commande n°${delivery.commandeId}`}</Title>
            <Body>{delivery.destination?.ville ?? 'Adresse non communiquée'}</Body>
            {delivery.destination?.contact && <Body>Contact : {delivery.destination.contact}</Body>}
            <Muted>
              Commande {delivery.commandeId} · Tournée {delivery.tourneeId} ·{' '}
              {STATUS_LABELS[delivery.statut]}
            </Muted>
          </Card>

          {route && (
            <Button title="Itinéraire" variant="secondary" onPress={() => void Linking.openURL(route)} />
          )}
          {delivery.statut === 'EN_ATTENTE' && (
            <Button title="Démarrer la livraison" disabled={busy} onPress={() => void setStatus('EN_COURS')} />
          )}
          {delivery.statut === 'EN_COURS' && (
            <Button title="Livrer (preuve)" onPress={() => router.push(`/driver/delivery/proof?id=${id}`)} />
          )}
          {isOpen(delivery) && (
            <>
              <Button
                title="Signaler un incident"
                variant="secondary"
                onPress={() => router.push(`/driver/delivery/incident?id=${id}`)}
              />
              <Button title="Échec de livraison" variant="danger" disabled={busy} onPress={confirmFailure} />
            </>
          )}

          {data.incidents.map((i) => (
            <Card key={i.id}>
              <Body>{INCIDENT_TYPES[i.type]}</Body>
              {i.description && <Body>{i.description}</Body>}
              <Muted>Incident {i.statut}</Muted>
            </Card>
          ))}
        </>
      )}
    </Screen>
  );
}
