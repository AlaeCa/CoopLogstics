import { File, Paths } from 'expo-file-system';
import * as ImagePicker from 'expo-image-picker';
import * as Location from 'expo-location';
import { router, useLocalSearchParams } from 'expo-router';
import { useRef, useState } from 'react';
import { Image, View } from 'react-native';
import SignatureScreen, { type SignatureViewRef } from 'react-native-signature-canvas';
import { useAuth } from '../../../auth/AuthProvider';
import { Body, Button, Muted, Screen } from '../../../ui';

const MAX_BYTES = 5 * 1024 * 1024;

export default function ProofScreen() {
  const id = Number(useLocalSearchParams<{ id: string }>().id);
  const { api } = useAuth();
  const [photo, setPhoto] = useState<string | null>(null);
  const [signature, setSignature] = useState<string | null>(null);
  const [drawing, setDrawing] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const pad = useRef<SignatureViewRef>(null);

  async function takePhoto() {
    const { granted } = await ImagePicker.requestCameraPermissionsAsync();
    if (!granted) return setError('Autorisez la caméra pour photographier la livraison.');
    const result = await ImagePicker.launchCameraAsync({ quality: 0.4 });
    if (!result.canceled) setPhoto(result.assets[0].uri);
  }

  async function submit() {
    setBusy(true);
    setError(null);
    try {
      const { granted } = await Location.requestForegroundPermissionsAsync();
      if (!granted) throw new Error('La localisation est obligatoire pour valider une livraison.');
      const { coords } = await Location.getCurrentPositionAsync({
        accuracy: Location.Accuracy.Balanced,
      });

      const form = new FormData();
      form.append('latitude', String(coords.latitude));
      form.append('longitude', String(coords.longitude));
      // expo/fetch exige un objet File : la forme {uri} de React Native n'est pas acceptée
      if (photo) {
        const file = new File(photo);
        if (file.size > MAX_BYTES) throw new Error('Photo trop lourde (5 Mo maximum).');
        form.append('photo', file as unknown as Blob);
      }
      if (signature) {
        const file = new File(Paths.cache, `signature-${id}.png`);
        file.create({ overwrite: true });
        file.write(signature.replace(/^data:image\/png;base64,/, ''), { encoding: 'base64' });
        form.append('signature', file as unknown as Blob);
      }

      await api.sendProof(id, form);
      router.back();
    } catch (e) {
      setError((e as Error).message);
      setBusy(false);
    }
  }

  return (
    <Screen error={error} scrollEnabled={!drawing}>
      <Muted>Une photo ou une signature suffit. Votre position est jointe.</Muted>
      <Button title={photo ? 'Reprendre la photo' : 'Prendre une photo'} variant="secondary" onPress={() => void takePhoto()} />
      {photo && <Image source={{ uri: photo }} style={{ height: 200, borderRadius: 12 }} />}

      <Body>Signature du destinataire {signature ? '✓' : ''}</Body>
      <View style={{ height: 240 }}>
        <SignatureScreen
          ref={pad}
          onBegin={() => setDrawing(true)}
          onEnd={() => {
            setDrawing(false);
            pad.current?.readSignature();
          }}
          onOK={setSignature}
          webStyle=".m-signature-pad--footer { display: none; }"
        />
      </View>
      <Button
        title="Effacer la signature"
        variant="secondary"
        onPress={() => {
          pad.current?.clearSignature();
          setSignature(null);
        }}
      />
      <Button title="Valider la livraison" disabled={busy || (!photo && !signature)} onPress={() => void submit()} />
    </Screen>
  );
}
