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

## Phase 5 — vérifications du 5 décembre 2026

Base Git de départ : 9354cf7 sur feat/order-coop-api. Maven clean verify avec Java 21, Boot 4.1.2 et BOM 2025.1.4 : 75 tests réussis, zéro ignoré. Le nouveau test vérifie l’absence de client Netflix dans le contexte autonome. Les tests API avec décodeur JWT de test restent distincts de la démonstration HTTP ci-dessous.

Les services existants server-config (8888), discovery (8761), Order (8084), Simulation (8085), Tournée (8083) et Cost Allocation (8086) ont démarré localement. Keycloak et PostgreSQL tournaient déjà. Quatre nouvelles bases sur 5436 ont isolé les migrations : order_coop, phase5_simulation, phase5_tournee et phase5_cost. Le Config Server a renvoyé le fichier commun du backend Git et sa révision (voir README). La priorité des variables Spring a permis de lancer Order sur sa base dédiée. Avec prefer-ip-address=true côté serveur de configuration, Eureka annonçait initialement une interface inaccessible pour Order lié à la boucle locale. Le profil discovery publie désormais 127.0.0.1 par défaut. GET du registre par nom ORDER-COOP-SERVICE puis GET de l’URL health publiée : HTTP 200, statut UP.

Démonstration P5-2ed7457f0 : les coopératives, rattachements utilisateurs et adresses géocodées ont été préparés en base de démonstration. Chaque membre a obtenu son propre JWT via Authorization Code avec PKCE. Le mapper de sujet du script Keycloak fournit sub, nécessaire au rattachement en base. Deux créations de commandes ont répondu 201, les deux exports 200, la lecture de la commande 1 par la coopérative 2 a répondu 404. Simulation puis conversion ont répondu 201. La soumission et les deux décisions ACCEPTÉES ont répondu 200, la tournée 1 est passée à PLANIFIEE. Le calcul PRORATA_POIDS a répondu 201, la consultation par tournée et les deux consultations par coopérative ont répondu 200. Coopérative 1 : 385,94 ; coopérative 2 : 424,53. Total 810,47. La devise n’est pas indiquée par le contrat. Le test a utilisé la conversion sans véhicule facultatif et sans affectation physique. Les deux décisions utilisent les endpoints Tournée existants ; leur acceptation ne démontre pas une vérification JWT côté Tournée. Aucun scénario de concurrence ou de recalcul destructif exécuté.

Les équipes doivent valider la délégation d’export par sélection, la protection des décisions côté Tournée, l’exclusion des affectations concurrentes et la ventilation des coûts. Le parcours actuel repose sur deux exports individuellement autorisés. Les contrats REST, la reprise après timeout et les contrats RabbitMQ sont consignés en fin de README.

## Phase 6 — reprise métier

Point de départ Git confirmé : 98788a5. Les changements de cette phase sont locaux. La migration V2 ajoute uniquement commande_import et commande_creneau. V1 reste intacte. Vérification exécutée avec Maven 3.10.0, Java 21 et des bases PostgreSQL 17.7 Testcontainers : clean verify réussi, 80 tests, aucun échec, aucune erreur, aucun ignoré. Les deux vrais modèles sous examples ont été lus et comparés lors du build.

Les tests HTTP démarrent Spring sur un port aléatoire et utilisent un décodeur JWT simulé. CSV et XLSX : 200 à la création et à la répétition, 409 sur clé réutilisée avec contenu modifié, 400 sur colis invalide, doublon ou fichier malformé. Après échec du deuxième groupe, le nombre de commandes reste identique. Réclamations : création 201, lecture propre 200, lecture étrangère 404, traitement par membre 403 et traitement administrateur 200. Facture lue dans sa coopérative : 200 ; lecture étrangère : 404. Créneaux incohérents : 400 ; valides : 200 ; suivi : 200. Le fournisseur géographique a été simulé par un serveur HTTP local. Aucun appel à un fournisseur public ni redémarrage des services des collègues.

Consulter CDC-COVERAGE.md pour les fonctions non livrées ou conditionnelles : pièces jointes (port de stockage seul), règle d’émission et devise, projection des données externes, prise en compte des contraintes par le planificateur, propriété des adresses. Décider du cycle des réclamations et de la convention des intervalles avant mise en exploitation. La date locale historique n’a pas été convertie rétroactivement.

## Passerelle — phase 7

Voir [la passation Gateway](../api-gateway/HANDOVER.md). La vérification indépendante d’Order par clean verify conserve les 80 tests. La passerelle relaie le bearer d’origine et Order vérifie toujours le membre actif et la coopérative. Les imports et lectures ont été testés sur une base de démonstration indépendante. La configuration locale accepte désormais ORDER_COOP_DB_PORT ; les variables standard SPRING_DATASOURCE_* restent prioritaires.

## Phase 8 — résultats vérifiés les 5 et 6 décembre 2026

Point de départ : 1b63640 sur feat/order-coop-api. Origin/main inspecté à 6c762d4. V1 et V2 sont inchangées. La migration V3 ajoute order_outbox, order_processed_event, order_tracking et order_finalized_share. Décision et contrats : [ADR 008](docs/ADR-008-rabbitmq.md). Procédure de démarrage : section Phase 8 du README.

Builds Maven Wrapper clean verify réussis : **82 tests Order et 3 Gateway**, zéro échec, erreur ou test ignoré. PostgreSQL 17.7 et RabbitMQ 4.1.4-management sous Testcontainers. Les tests vérifient entre autres le retour mandatory sans binding, la confirmation après liaison, la reprise après arrêt du broker, le rollback et le rejeu des imports, le retry après une erreur SQL injectée, la déduplication, un événement ancien et le rejet en DLQ. La table de parts finalisées reste vide tant que le contrat Cost Allocation est en discussion.

Parcours local avec PostgreSQL 5436, Keycloak 8180, Eureka 8761, Gateway 8080, Order 18084 et RabbitMQ 5673/15673. Bases dédiées phase8_events_demo et phase8_delivery_demo. Deux observations distinctes :

1. POST /api/commandes via Gateway avec PKCE : 201. OrderCreated de la commande 1 lu dans demo.phase8.simulation. Affectation et statut émis par un producteur de test, suivi 200 et un seul traitement du statut rejoué. Broker suspendu : création de la commande 2 à 201, outbox PENDING. Après redémarrage : PUBLISHED.
2. Delivery PR #11 exécuté à partir d’une copie temporaire du commit 104e798 avec ses migrations Prisma. POST commande 3 : 201. Affectation de tournée 8303 produite par le pilote de test, reçue par Order ET Delivery. Delivery a créé la livraison 1. PATCH /deliveries/1/status : 200, véritable publication delivery.status.changed. GET /api/commandes/3/suivi via Gateway : 200, tournée 8303, livraison 1, EN_COURS. Même événement réémis : une entrée de déduplication. Lecture depuis la coopérative 2 : 404.

Pour reproduire le deuxième parcours, préparer une commande avec le membre A, démarrer Delivery PR #11 sur sa propre base et le même vhost, puis publier sur route.assigned un objet avec eventId unique, tourneeId et commandeIds contenant la commande créée. Lire GET /deliveries?tourneeId={id}, envoyer {"statut":"EN_COURS"} sur PATCH /deliveries/{livraisonId}/status et relire le suivi avec le JWT du membre A. La queue d’observation doit être liée avant la publication pour inspecter un message. Aucun producteur Tournée, abonné Simulation ni événement Cost Allocation finalisé n’a été présenté comme existant.

## Phase 9 — passation

Sur 8c32271, V4 ajoute la décision et les justificatifs privés en PostgreSQL. Détails des endpoints dans README et des arbitrages dans CDC-COVERAGE. Maven Wrapper clean verify : Order 86, Gateway 3, zéro échec, erreur ou ignoré. La suite inclut PostgreSQL et RabbitMQ Testcontainers, un rollback forcé du stockage et un serveur Delivery simulé pour la lecture des preuves.

Démonstration réelle PKCE sur Gateway 8080, Order 18084, base dédiée phase9_docs_demo : commande 201, réclamation 201, PNG 201, téléchargement 200 identique octet pour octet, autre coopérative 404. Synthèse 200 : une commande et aucune part finalisée. Pour un rejet, fournir un motif. Les anciennes décisions sans auteur ni date ne sont pas reconstituées.
