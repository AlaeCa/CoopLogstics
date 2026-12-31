import * as Location from 'expo-location';
import { useEffect, useRef, useState } from 'react';
import { useAuth } from '../auth/AuthProvider';

const MIN_INTERVAL_MS = 30_000;

/** Envoi de la position tant que l'application est au premier plan. */
export function useGpsSharing(enabled: boolean, tourneeIds: string[]) {
  const { api } = useAuth();
  const [message, setMessage] = useState<string | null>(null);
  const lastSent = useRef(0);
  const key = tourneeIds.join(',');

  useEffect(() => {
    if (!enabled || !key) {
      setMessage(null);
      return;
    }
    let subscription: Location.LocationSubscription | undefined;
    let cancelled = false;

    (async () => {
      const { granted } = await Location.requestForegroundPermissionsAsync();
      if (!granted) return setMessage('Autorisez la localisation pour partager votre position.');
      const sub = await Location.watchPositionAsync(
        { accuracy: Location.Accuracy.Balanced, timeInterval: MIN_INTERVAL_MS, distanceInterval: 50 },
        async ({ coords }) => {
          // iOS ignore timeInterval : on limite nous-mêmes le débit
          if (Date.now() - lastSent.current < MIN_INTERVAL_MS) return;
          lastSent.current = Date.now();
          try {
            for (const id of key.split(',')) {
              await api.sendPosition(id, coords.latitude, coords.longitude);
            }
            setMessage(`Position envoyée à ${new Date().toLocaleTimeString('fr-FR')}`);
          } catch (e) {
            setMessage((e as Error).message);
          }
        },
      );
      if (cancelled) sub.remove();
      else subscription = sub;
    })().catch(() => setMessage('Position indisponible.'));

    return () => {
      cancelled = true;
      subscription?.remove();
    };
  }, [enabled, key, api]);

  return message;
}
