import { Redirect } from 'expo-router';

/** Cible du retour Keycloak (cooplogistics://auth). */
export default function AuthCallback() {
  return <Redirect href="/" />;
}
