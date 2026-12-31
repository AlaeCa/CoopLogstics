import { router, useLocalSearchParams } from 'expo-router';
import type { Address } from '../../../api/types';
import { useAuth } from '../../../auth/AuthProvider';
import { useResource } from '../../../hooks/useResource';
import { Body, Button, Card, Muted, Screen, Title } from '../../../ui';

const place = (a: Address | null) => (a ? `${a.libelle}, ${a.ville}` : 'non renseignée');

export default function OrderScreen() {
  const id = Number(useLocalSearchParams<{ id: string }>().id);
  const { api } = useAuth();
  const { data, error, loading, reload } = useResource(async () => {
    const { cooperativeId } = await api.me();
    const [order, tracking] = await Promise.all([api.order(cooperativeId, id), api.tracking(id)]);
    return { order, tracking };
  }, [id]);

  return (
    <Screen loading={loading} error={error} onRefresh={reload}>
      {data && (
        <>
          <Card>
            <Title>{data.order.reference}</Title>
            <Body>Commande : {data.order.statut}</Body>
            <Body>Livraison : {data.tracking.statutLivraison ?? 'pas encore planifiée'}</Body>
            {data.tracking.derniereSynchronisation && (
              <Muted>
                Mis à jour le {new Date(data.tracking.derniereSynchronisation).toLocaleString('fr-FR')}
              </Muted>
            )}
          </Card>
          <Card>
            <Muted>Départ</Muted>
            <Body>{place(data.order.adresseOrigine)}</Body>
            <Muted>Destination</Muted>
            <Body>{place(data.order.adresseDestination)}</Body>
          </Card>
          {data.order.colis.map((c) => (
            <Card key={c.id}>
              <Body>{c.designation}</Body>
              <Muted>
                {c.codeSuivi} · {c.poids} kg
              </Muted>
            </Card>
          ))}
          <Button title="Faire une réclamation" variant="secondary" onPress={() => router.push(`/member/order/claim?id=${id}`)} />
        </>
      )}
    </Screen>
  );
}
