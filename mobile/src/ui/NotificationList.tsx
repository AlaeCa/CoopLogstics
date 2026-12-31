import { useAuth } from '../auth/AuthProvider';
import { useResource } from '../hooks/useResource';
import { Body, Card, Muted, Screen } from '.';

export function NotificationList() {
  const { api } = useAuth();
  const { data, error, loading, reload } = useResource(api.notifications);
  return (
    <Screen loading={loading} error={error} onRefresh={reload}>
      {data?.length === 0 && <Muted>Aucune notification.</Muted>}
      {data?.map((n) => (
        <Card key={n.id}>
          <Body>{n.message}</Body>
          <Muted>{n.type}</Muted>
        </Card>
      ))}
    </Screen>
  );
}
