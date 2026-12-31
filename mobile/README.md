# CoopLogistics Mobile (React Native + Expo SDK 58)

Deux espaces selon le rôle Keycloak :

| Rôle | Fonctions |
|---|---|
| `CHAUFFEUR` | Ses livraisons, itinéraire, démarrage, preuve (photo/signature + GPS), incidents, échec, partage de position, notifications |
| `MEMBRE_COOP`, `ADMIN_COOP` | Commandes, colis, suivi, réclamations, notifications |

## Démarrer

1. Lancer le backend : infrastructure (`docker compose up -d`), Keycloak, Eureka, order-coop-service, delivery-service et api-gateway.
   - Le realm a changé. `start-keycloak.ps1` ne réimporte pas un conteneur existant : faire `docker rm -f cooplogistics-keycloak` puis relancer le script (les données du realm local sont recréées).
   - Base livraison : `npm run db:deploy` dans `backend/services/delivery-service`.
2. Application :

```bash
cd mobile
cp .env.example .env
npm ci
adb reverse tcp:8080 tcp:8080    # Android en USB ou émulateur
adb reverse tcp:8180 tcp:8180
adb reverse tcp:8081 tcp:8081
npx expo start
```

Si Expo Go sur le téléphone ne prend pas en charge le SDK 58, utiliser `npx expo run:android`.

Sur iPhone physique (ou sans `adb reverse`), `localhost` ne fonctionne pas : il faut exposer la passerelle et Keycloak sur l'adresse IP du PC, avec le même issuer côté Keycloak, services et application.

## Créer des données de démonstration

Comptes : `demo-chauffeur` et `demo-coop-a` (mots de passe générés par `start-keycloak.ps1`). `demo-coop-a` doit aussi exister dans la base order-coop (voir son README).

Affecter une livraison au chauffeur avec un jeton `PLATEFORME_ADMIN` ; `chauffeurId` est le `sub` Keycloak de `demo-chauffeur` (identifiant affiché dans la console Keycloak) :

```http
POST http://localhost:8080/deliveries
{ "commandeId": 1, "tourneeId": 1, "chauffeurId": "<sub>",
  "destination": { "libelle": "Dépôt Atlas", "ville": "Meknès", "latitude": 33.89, "longitude": -5.55 } }
```

## Vérifier

```bash
npm run typecheck
npm test
```

## Limites connues

- Pas de mode hors ligne : une action sans réseau échoue avec un message et doit être refaite.
- GPS envoyé seulement avec l'application ouverte sur l'accueil chauffeur (l'arrière-plan demande un build natif).
- Pas de création de commande : les membres ne peuvent pas lister les adresses (réservé aux administrateurs).
- Pas de notifications push : la liste est lue à l'ouverture de l'écran.
- Le service tournée ne publie pas encore `route.assigned`. Il devra envoyer `chauffeurId` (le `keycloakId` du chauffeur) et `destinations` :
  `{ "eventId", "tourneeId", "commandeIds": [1], "chauffeurId", "destinations": [{ "commandeId": 1, "ville": "Fès" }] }`
- Le déploiement cloud (`infra/`) n'a pas été modifié : rôle, client mobile et routes à y reporter.
