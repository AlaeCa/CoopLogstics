import { router, useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { INCIDENT_TYPES, type IncidentType } from '../../../api/types';
import { useAuth } from '../../../auth/AuthProvider';
import { Button, Input, Row, Screen } from '../../../ui';

export default function IncidentScreen() {
  const id = Number(useLocalSearchParams<{ id: string }>().id);
  const { api } = useAuth();
  const [type, setType] = useState<IncidentType | null>(null);
  const [description, setDescription] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function submit() {
    setBusy(true);
    try {
      await api.reportIncident(id, type!, description.trim() || undefined);
      router.back();
    } catch (e) {
      setError((e as Error).message);
      setBusy(false);
    }
  }

  return (
    <Screen error={error}>
      <Row>
        {(Object.keys(INCIDENT_TYPES) as IncidentType[]).map((t) => (
          <Button
            key={t}
            title={INCIDENT_TYPES[t]}
            variant={t === type ? 'primary' : 'secondary'}
            onPress={() => setType(t)}
          />
        ))}
      </Row>
      <Input
        placeholder="Description (facultative)"
        value={description}
        onChangeText={setDescription}
        maxLength={500}
        multiline
      />
      <Button title="Envoyer" disabled={!type || busy} onPress={() => void submit()} />
    </Screen>
  );
}
