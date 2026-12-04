# Keycloak local

Image fixee `quay.io/keycloak/keycloak:26.4.7`. Realm `cooplogistics`; SPA Authorization Code + PKCE S256; client bearer `order-coop-api` pour l'audience; client confidentiel de service avec `SERVICE_TECHNIQUE`. Aucun flux ROPC ni secret client utilisateur.

Le script genere les identifiants au premier lancement et les conserve avec Windows DPAPI sous `.local/`, ignore par Git. Le template realm contient des marqueurs, jamais de mot de passe. Les sujets Keycloak doivent etre lies a `Utilisateur.keycloakId` dans PostgreSQL avant les tests membres. Les rattachements ne sont pas inventes ni charges automatiquement.

Roles documentes dans cette phase : `MEMBRE_COOP` pour lire/creer dans sa cooperative; `ADMIN_COOP` pour les commandes, adresses partagees et gestion de sa cooperative; `PLATEFORME_ADMIN` pour administration globale; `SERVICE_TECHNIQUE` pour appels machine cibles et API service. V1 n'a pas de proprietaire d'adresse, donc membre sans acces aux routes d'adresse generales.
