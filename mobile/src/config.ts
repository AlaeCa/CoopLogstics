export const config = {
  apiUrl: (process.env.EXPO_PUBLIC_API_URL ?? 'http://localhost:8080').replace(/\/$/, ''),
  issuer: process.env.EXPO_PUBLIC_KEYCLOAK_ISSUER ?? 'http://localhost:8180/realms/cooplogistics',
  clientId: process.env.EXPO_PUBLIC_KEYCLOAK_CLIENT_ID ?? 'cooplogistics-mobile',
};
