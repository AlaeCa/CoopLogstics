import { useState } from 'react';
import { useAuth } from '../../auth/AuthProvider';
import { useResource } from '../../hooks/useResource';
import { Body, Button, Card, Muted, Screen, Title } from '../../ui';

export default function ClaimsScreen() {
  const { api } = useAuth();
  const [page, setPage] = useState(0);
  const { data, error, loading, reload } = useResource(() => api.claims(page), [page]);

  return (
    <Screen loading={loading} error={error} onRefresh={reload}>
      {data?.content.length === 0 && <Muted>Aucune réclamation.</Muted>}
      {data?.content.map((c) => (
        <Card key={c.id}>
          <Title>{c.type}</Title>
          <Body>{c.description}</Body>
          <Muted>
            Commande n°{c.commandeId} · {c.statut}
          </Muted>
        </Card>
      ))}
      {page > 0 && <Button title="Précédent" variant="secondary" onPress={() => setPage(page - 1)} />}
      {data && page + 1 < data.totalPages && (
        <Button title="Suivant" variant="secondary" onPress={() => setPage(page + 1)} />
      )}
    </Screen>
  );
}
