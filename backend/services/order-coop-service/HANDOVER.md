# Handover — Order & Coop

## Branche et périmètre

Phase 3 réalisée localement sur `feat/order-coop-api`. Aucun commit, push,
merge, changement dans un autre service ou modification de V1 n'est effectué.

## Architecture de sécurité

Keycloak émet les JWT; Spring Security OAuth2 Resource Server vérifie signature,
issuer, audience et dates. `KeycloakRoleConverter` extrait les rôles realm/client.
`CooperativePrincipalResolver` utilise le `sub` pour charger l'utilisateur actif
et son rattachement depuis PostgreSQL. `CooperativeAuthorizationService` centralise
les permissions; `CooperativeContextFilter` masque les commandes/colis hors
coopérative. L'application est stateless et fermée par défaut.

Les routes générales d'adresse restent limitées à l'administration et au service
technique: le schéma V1 ne possède aucun propriétaire coopératif pour une adresse.
Les tokens techniques requièrent également un utilisateur actif lié à leur `sub`;
ce lien doit être établi explicitement en base.

## Démarrage local

1. `scripts/start-keycloak.ps1` lance Keycloak `26.4.7` sur loopback et importe
   le realm `cooplogistics`.
2. Le script génère les identifiants localement dans `.local/` avec DPAPI; ils ne
   sont ni versionnés ni affichés.
3. Configurer le datasource local, démarrer le service sur 8084, puis rattacher
   les sujets Keycloak aux utilisateurs actifs en base avant les requêtes métier.
4. La démonstration doit utiliser un JWT obtenu avec PKCE ou Client Credentials;
   ne pas activer de flux password/ROPC.

## Tests et limites

Résultat Maven observé: 74 tests, 0 échec, 0 erreur (30 tests phase 1,
18 unitaires de service, 24 tests HTTP, 2 validateurs JWT). PostgreSQL 17.7
Testcontainers exécute V1 puis Hibernate `validate`. Les tests HTTP remplacent
le `JwtDecoder` pour injecter des principals synthétiques; ils testent les
permissions, pas la signature cryptographique. `JwtValidationTests` couvre
issuer, audience et expiration.

La démonstration réelle a obtenu un token Client Credentials de Keycloak,
vérifié JWK/issuer/audience/rôle par l'API: liste coopérative 200 (une ligne),
page commande 200 (vide), sans bearer token 401. Le rôle technique ne possède
pas `PLATEFORME_ADMIN`; son utilisateur actif en base est rattaché à une seule
coopérative. Dans la même base jetable, les sujets `demo-coop-a` et `demo-coop-b`
sont rattachés à deux coopératives distinctes. Le client frontend PKCE est
importé, mais le formulaire login PKCE n'a pas été validé de bout en bout.
Direct Access Grants est désactivé pour les clients applicatifs; le script utilise
le bootstrap `admin-cli` uniquement pour le provisionnement local du rôle machine.

`mvn verify` exécute tous les tests avec succès puis échoue au goal
`spring-boot:repackage`: Windows refuse de renommer le JAR dans `target/`, car
un processus le tient ouvert. `mvn clean verify` échoue au préalable au goal
`clean` sur le même handle. Aucun processus ni fichier n'a été supprimé; un
déverrouillage local est nécessaire avant d'obtenir un build Maven entièrement
vert. Le port 8084 était déjà occupé; la démonstration a utilisé 8085. Le service
de démonstration est arrêté; Keycloak et la base jetable peuvent être arrêtés
après reprise par l'utilisateur.

À confirmer avant mise en production: permissions métier, transitions de statut,
attribution coopérative des adresses sans propriétaire V1, provisionnement
utilisateurs/service-account, et issuer/CORS des environnements. Vérifier avant
merge: `mvnw.cmd -B -ntp verify`, scan de secrets et contrat frontend. Cette phase
n'inclut ni Docker applicatif, ni pipeline CI/CD, ni modification d'autres services.

## Décisions à confirmer

- Matrice exacte des droits métier, notamment transitions de statut.
- Attribution opérationnelle des identités techniques et permissions minimales.
- Synchronisation des utilisateurs Keycloak avec la table `utilisateur`.
- CORS de production et issuer/audience selon l'environnement.
- Stratégie pérenne des adresses sans propriétaire dans le modèle métier.
