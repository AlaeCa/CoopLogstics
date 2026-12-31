import { router, useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { useAuth } from '../../../auth/AuthProvider';
import { Button, Input, Screen } from '../../../ui';

export default function ClaimScreen() {
  const id = Number(useLocalSearchParams<{ id: string }>().id);
  const { api } = useAuth();
  const [type, setType] = useState('');
  const [description, setDescription] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function submit() {
    setBusy(true);
    try {
      await api.openClaim(id, type.trim(), description.trim());
      router.back();
    } catch (e) {
      setError((e as Error).message);
      setBusy(false);
    }
  }

  return (
    <Screen error={error}>
      <Input placeholder="Motif (ex. retard, colis abîmé)" value={type} onChangeText={setType} maxLength={50} />
      <Input placeholder="Description" value={description} onChangeText={setDescription} maxLength={4000} multiline />
      <Button title="Envoyer" disabled={busy || !type.trim() || !description.trim()} onPress={() => void submit()} />
    </Screen>
  );
}
