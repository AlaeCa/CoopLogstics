import { router } from 'expo-router';
import { useState } from 'react';
import { useAuth } from '../../auth/AuthProvider';
import { useResource } from '../../hooks/useResource';
import { Body, Button, Card, Muted, Row, Screen, Title } from '../../ui';

export default function MemberHome() {
  const { api, signOut } = useAuth();
  const [page, setPage] = useState(0);
  const { data, error, loading, reload } = useResource(
    async () => {
      const { cooperativeId } = await api.me();
      return api.orders(cooperativeId, page);
    },
    [page],
  );

  return (
    <Screen loading={loading} error={error} onRefresh={reload}>
      {data?.content.length === 0 && <Muted>Aucune commande.</Muted>}
      {data?.content.map((o) => (
        <Card key={o.id} onPress={() => router.push(`/member/order/${o.id}`)}>
          <Title>{o.reference}</Title>
          <Body>{o.statut}</Body>
          <Muted>
            {o.poidsTotal} kg · créée le {new Date(o.dateCreation).toLocaleDateString('fr-FR')}
          </Muted>
        </Card>
      ))}
      {data && data.totalPages > 1 && (
        <Row>
          <Button title="Précédent" variant="secondary" disabled={page === 0} onPress={() => setPage(page - 1)} />
          <Muted>
            Page {page + 1} / {data.totalPages}
          </Muted>
          <Button title="Suivant" variant="secondary" disabled={page + 1 >= data.totalPages} onPress={() => setPage(page + 1)} />
        </Row>
      )}
      <Button title="Réclamations" variant="secondary" onPress={() => router.push('/member/claims')} />
      <Button title="Notifications" variant="secondary" onPress={() => router.push('/member/notifications')} />
      <Button title="Se déconnecter" variant="secondary" onPress={signOut} />
    </Screen>
  );
}
