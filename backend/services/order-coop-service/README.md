# Order & Coop — persistance, API et sécurité

Ce service utilise Java 21, Spring Boot 4.1.2 et PostgreSQL 17. La phase 2 a ajouté
les API coopératives, adresses et commandes. La phase 3 protège les API avec
OAuth2 Resource Server, JWT Keycloak et une résolution de coopérative depuis PostgreSQL.
Le profil `local-demo` est interdit; aucune route métier n'est disponible sans
bearer token valide.

## Compilation et tests

Depuis ce dossier, avec Java 21 et Docker Desktop d?marr? (conteneurs Linux) :

```powershell
.\mvnw.cmd -version
.\mvnw.cmd -B -ntp compile
.\mvnw.cmd -B -ntp verify
```

Sous Linux/macOS : `./mvnw -B -ntp verify`.

Les tests d?marrent PostgreSQL 17.7 avec Testcontainers 2.0.5 (version g?r?e par
le BOM Spring Boot), un port h?te al?atoire et une base `order_coop_test`.
Aucune base existante ni aucun volume persistant n'est utilis?. Docker doit ?tre
disponible : l'absence de Docker fait ?chouer les tests, elle ne les ignore pas.
Les identifiants de test sont jetables et ne servent jamais au d?veloppement.

Flyway ex?cute la V1 originale, puis Hibernate valide le sch?ma. Les tests
exercent les sept repositories, la pagination, les filtres coop?ratifs, les
relations LAZY, les valeurs initiales et les contraintes PostgreSQL r?elles.
Les ?critures de chaque test sont annul?es transactionnellement. Testcontainers
arr?te et nettoie uniquement ses propres ressources ?ph?m?res.

Les rapports se trouvent dans `target/surefire-reports/`. Le JAR est produit dans
`target/`. H2, `create-drop` et la d?sactivation de Flyway ont ?t? retir?s du profil
de test : ils ne validaient pas les migrations PostgreSQL.

## Base locale d?di?e

Le fichier `compose.yaml` est propre ? ce service et ne modifie pas le Compose
partag? ? la racine. Il cr?e une instance s?par?e, la base `order_coop`, le compte
local `order_coop` et un volume dans le projet Compose `cooplogistics-order-coop`.
Le port PostgreSQL est li? ? `127.0.0.1:5435`. L'application ?coute sur 8084.
Le compte initial de l'image PostgreSQL est administrateur de cette instance de
d?veloppement isol?e ; ce n'est pas un mod?le de permissions de production.

Saisir un mot de passe local sans l'inscrire dans le d?p?t :

```powershell
$secret = Read-Host 'Mot de passe PostgreSQL local' -AsSecureString
$env:ORDER_COOP_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
docker compose -f compose.yaml config --quiet
docker compose -f compose.yaml up -d --wait
.\mvnw.cmd spring-boot:run
```

Variables applicatives :

| Variable | Valeur par d?faut |
|---|---|
| `ORDER_COOP_DB_URL` | `jdbc:postgresql://localhost:5435/order_coop` |
| `ORDER_COOP_DB_USERNAME` | `order_coop` |
| `ORDER_COOP_DB_PASSWORD` | Obligatoire, aucune valeur de repli |
| `PORT` | `8084` |
| `ORDER_COOP_DB_PORT` | `5435`, publication Compose uniquement |

Si le port Compose est chang?, adapter aussi `ORDER_COOP_DB_URL`.
Un mot de passe d'initialisation ne change pas le mot de passe d'un volume d?j?
initialis?. Ne pas supprimer le volume pour r?soudre un probl?me d'identifiants.
Pour arr?ter la base sans supprimer ses donn?es :

```powershell
docker compose -f compose.yaml stop
```

V1 est conserv?e octet pour octet. `ddl-auto=validate`, `open-in-view=false`,
`validate-on-migrate=true`, `baseline-on-migrate=false` et `clean-disabled=true`
sont les valeurs applicatives. Toute ?volution du sch?ma devra passer par une
nouvelle migration, apr?s validation du mod?le. Ne pas viser la base partag?e
historique `cooplogistics`.

## Config Server

Le client Config reste dans le POM, mais est d?sactiv? par d?faut pour rendre le
socle autonome et ?viter l'ancienne base commune publi?e par l'?quipe.
Le profil explicite `configserver` active un import obligatoire : une panne du
serveur ne doit pas ?tre silencieusement ignor?e dans ce mode.

Le fichier partag? `server-config/src/main/resources/config/order-coop-service.yaml`
indique le port 8084, mais encore la base historique. Il n'a pas ?t? modifi?.
Le serveur configur? utilise un d?p?t Git externe ; sa disponibilit? et son
contenu effectif ne sont pas attest?s par les tests PostgreSQL.

Avant d'utiliser ce profil, imposer les param?tres de connexion de la base d?di?e
avec les variables Spring standard (prioritaires sur la configuration import?e) :

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5435/order_coop'
$env:SPRING_DATASOURCE_USERNAME = 'order_coop'
$env:SPRING_DATASOURCE_PASSWORD = $env:ORDER_COOP_DB_PASSWORD
$env:CONFIG_SERVER_URL = 'http://localhost:8888'
$env:SPRING_PROFILES_ACTIVE = 'configserver'
.\mvnw.cmd spring-boot:run
```

Ces variables doivent ?tre retir?es de la session quand ce mode n'est plus voulu.
La migration de la configuration distante vers la base d?di?e n?cessite une
coordination avec son responsable ; elle n'a pas ?t? effectu?e dans cette phase.

## Entit?s et repositories

Les colonnes SQL obligatoires sont marqu?es `nullable=false`, et les relations
obligatoires `optional=false`. Toutes les relations restent LAZY et unidirectionnelles.
Les champs optionnels restent optionnels, notamment `Utilisateur.cooperative`.

Les d?fauts d?j? d?finis dans V1 sont repris en Java : utilisateur actif, colis
non fragile et non p?rissable, totaux de commande ? z?ro. Une valeur explicite
n'est pas ?cras?e. Un bool?en ou un total explicitement remis ? null reste invalide.
`@PrePersist` initialise uniquement une date de cr?ation absente. Les dates
restent `LocalDateTime` comme V1 (`TIMESTAMP` sans fuseau) ; leur politique de
fuseau devra ?tre d?cid?e avant une exploitation distribu?e. La date d'?mission
d'une facture n'est pas invent?e : V1 ne d?finit pas de d?faut.

Les sept interfaces ?tendent `JpaRepository`. Les trois repositories initiaux
ont ?t? pr?serv?s puis compl?t?s ; leurs m?thodes existantes restent disponibles.
Les listes futures disposent de variantes pagin?es. Les recherches simples sont
d?riv?es par Spring Data, sans JPQL ou JOIN FETCH ajout? sans besoin de lecture.

Les m?thodes suffix?es par `Cooperative_Id` filtrent directement ou via la
commande. Elles pr?parent l'isolation, mais ne constituent pas une autorisation :
`findAll` et `findById` restent h?rit?s. Le futur service m?tier devra obtenir
l'identit? de confiance et appeler les m?thodes appropri?es.

D?cisions du mod?le restant ? valider :

- Propri?t? des adresses : V1 n'a aucun propri?taire coop?ratif. Aucune m?thode
  ne pr?tend isoler un carnet d'adresses qui n'est pas mod?lis?.
- Coh?rence entre la coop?rative d'une facture et celle de sa commande : les
  deux FK existent, mais V1 n'impose pas leur ?galit?. Les recherches de factures
  filtrent leur propre coop?rative ; l'invariant d'?criture reste ? d?finir.
- Valeurs m?tier des r?les et types ; le cycle de commande propos? en phase 2 est d?crit ci-dessous.
- Idempotence interservices et politique de cr?ation de facture. La cr?ation de
  commande avec colis, les totaux et les r?f?rences sont maintenant impl?ment?s.

Aucun de ces points n'a ?t? contourn? par une modification de V1.


## Phase 3 — sécurité Keycloak

Les API sont protégées par OAuth2 Resource Server et JWT. Le profil `local-demo`
est interdit; les appels sans bearer token valide reçoivent 401. Aucun secret ou
mot de passe n'est stocké dans Git.

La configuration commune consultée sur `origin/main` ne fournit pas de realm
réutilisable. Le Keycloak local est épinglé à `quay.io/keycloak/keycloak:26.4.7`
et lié à `127.0.0.1:8180`. `scripts/start-keycloak.ps1` importe le realm
`cooplogistics`; les mots de passe générés restent sous `.local/` avec DPAPI.
Le realm définit le frontend public Authorization Code + PKCE S256, l'audience
`order-coop-api` et le client technique confidentiel pour Client Credentials.
La base doit lier chaque `sub` à une ligne `utilisateur.keycloak_id` active;
aucun rattachement coopératif n'est supposé par le token.

Le Resource Server valide signature JWK, issuer, dates et audience. Il est
stateless. CSRF est désactivé car l'API accepte les bearer tokens en en-tête et
n'utilise aucun cookie. CORS n'autorise aucune origine par défaut; la liste
`ORDER_COOP_CORS_ORIGINS` doit être explicitement configurée, sans credentials.
Seul `/actuator/health` est public; Swagger/OpenAPI exige un bearer token et
les autres routes Actuator sont bloquées. Toute route inconnue est refusée.

Matrice minimale proposée faute de matrice RBAC commune :

| Rôle | Permissions |
|---|---|
| `MEMBRE_COOP` | Créer/lire les commandes de sa coopérative, lire colis et export Simulation associé |
| `ADMIN_COOP` | Permissions membre, administrer sa coopérative, utiliser les endpoints d'adresses partagées |
| `PLATEFORME_ADMIN` | Administration globale des coopératives, commandes et adresses |
| `SERVICE_TECHNIQUE` | Appels serveur-à-serveur limités par identifiant coopératif |

V1 ne rattache pas les adresses à une coopérative. Par décision validée, seuls
les rôles administrateur et service technique utilisent les endpoints d'adresse
généraux; les membres utilisent les adresses de leurs commandes. Les ressources
hors coopérative répondent 404. Les permissions exactes du client technique et
les transitions de statut restent à confirmer par le métier avant production.

Pour démarrer Keycloak localement, lancer `.\scripts\start-keycloak.ps1` depuis
ce dossier. Direct Access Grants/password grant est désactivé pour les clients
frontend et technique. Le script utilise le compte bootstrap `admin-cli`
uniquement pour provisionner le rôle SERVICE_TECHNIQUE dans le realm local; ce
n'est pas un parcours de connexion utilisateur. Utiliser PKCE pour les comptes
frontend et Client Credentials pour le client serveur. Ne jamais copier les
secrets générés ou les tokens dans le dépôt ou dans un rapport.

Le test HTTP local avec le client technique a validé un JWT réellement émis par
Keycloak : audience `order-coop-api`, rôle `SERVICE_TECHNIQUE`, lectures limitées
à la coopérative rattachée au `sub` en base (200); appel sans token (401). Le
conteneur de démonstration PostgreSQL n'utilisait aucune base/volume existant.
Dans cette base éphémère, les deux comptes `demo-coop-a` et `demo-coop-b` ont
été liés à deux `cooperative_id` distincts; l'identité de service est liée à une
seule coopérative.
La configuration PKCE du client frontend est importée; le parcours navigateur
n'a pas fait partie de cette vérification HTTP.

Dernier résultat `mvn verify` : 74 tests exécutés, 0 échec, 0 erreur, puis échec
du goal `spring-boot:repackage` car Windows ne pouvait pas renommer le JAR dans
`target/` (fichier utilisé par un autre processus). `mvn clean verify` a confirmé
le verrou au goal `clean` avant de lancer les tests. Aucun processus ni fichier
verrouillé n'a été arrêté/supprimé. Libérer le handle local, puis relancer
`.\mvnw.cmd -B -ntp verify`.

## Phase 2 — contrat REST

### Architecture

- `controller` : routes HTTP, validation des entr?es, codes 201/200 et Location.
- `dto` : records de requ?te/r?ponse, s?par?s des entit?s et valid?s avec Jakarta.
- `mapper` : transformations explicites, sans d?pendance de g?n?ration.
- `service` : transactions, calculs, r?gles et appels aux repositories.
- `exception` : `ProblemDetail` homog?ne, sans message SQL ni stack trace expos?.
- `config` : OpenAPI et point central de contr?le d'acc?s coop?ratif.

Toutes les d?pendances sont inject?es par constructeur. Les entit?s ne sortent
jamais directement des controllers. Le mapping des d?tails se fait dans la
transaction de lecture ; un EntityGraph charge uniquement les deux adresses.
Les colis sont charg?s s?par?ment et tri?s par id. Les listes de commandes
n'incluent pas les collections, pour pr?server la pagination.

### Activation locale

Apr?s d?marrage de la base d?di?e et d?finition du mot de passe :

```powershell
.\mvnw.cmd spring-boot:run
```

L'application écoute sur `127.0.0.1:8084` et exige un token du realm Keycloak
configuré. Un `cooperativeId` fourni par le client n'est jamais une preuve
d'appartenance.

- Sant? : `http://127.0.0.1:8084/actuator/health`
- Swagger UI : `http://127.0.0.1:8084/swagger-ui/index.html`
- OpenAPI JSON : `http://127.0.0.1:8084/v3/api-docs`

Springdoc `3.2.1` est d?clar? compatible avec Boot 4.1 par la matrice officielle :
https://springdoc.org/#what-is-the-compatibility-matrix-of-springdoc-openapi-with-spring-boot
La compatibilit? r?elle est ?galement test?e par une requ?te HTTP ? `/v3/api-docs`
et au HTML Swagger avec Boot 4.1.2, sans changement de version Boot.

### Endpoints

| M?thode | Route | R?sultat |
|---|---|---|
| POST | `/api/cooperatives` | Cr?ation, 201 |
| GET | `/api/cooperatives?page=0&size=20` | Page tri?e par id |
| GET | `/api/cooperatives/{id}` | D?tail |
| PUT | `/api/cooperatives/{id}` | Remplacement des informations |
| POST | `/api/adresses` | Cr?ation, 201 |
| GET | `/api/adresses?ville=Rabat&page=0&size=20` | Page, ville optionnelle |
| GET | `/api/adresses/{id}` | D?tail |
| POST | `/api/commandes` | Commande et colis atomiques, 201 |
| GET | `/api/commandes?cooperativeId=1&statut=EN_ATTENTE&page=0&size=20` | Page ; statut optionnel |
| GET | `/api/commandes/{id}?cooperativeId=1` | Adresses, colis et totaux |
| PATCH | `/api/commandes/{id}/statut?cooperativeId=1` | Transition contr?l?e |
| GET | `/api/commandes/{id}/simulation?cooperativeId=1` | Objet attendu par Simulation |

Pagination : page >= 0, size entre 1 et 100. R?ponse stable avec `content`, `page`,
`size`, `totalElements`, `totalPages`. Les commandes sont tri?es par date de cr?ation
d?croissante puis id d?croissant. Le p?rim?tre coop?ratif est obligatoire pour
leurs lectures, listes et transitions. Une commande hors p?rim?tre r?pond 404.

### R?gles m?tier et propositions r?versibles

**R?gles document?es / existantes :** une commande contient au moins un colis ;
les contraintes de pr?cision, nullabilit? et unicit? de V1 s'appliquent. Une
commande appartient ? une coop?rative. La r?gle d'une seule tourn?e active est
la responsabilit? de `tournee`, pas une nouvelle relation SQL dans Order.

**Calculs :** sommes BigDecimal c?t? serveur, sans arrondi silencieux. Chaque
poids est strictement positif, chaque volume non n?gatif, avec 3 d?cimales maximum.
Les totaux doivent tenir dans NUMERIC(12,3). Les champs inconnus sont refus?s : le
client ne peut fournir ni totaux, ni r?f?rence, ni codes de suivi, ni statut initial.
Les r?f?rences utilisent UUID et les contraintes UNIQUE de V1 restent l'autorit?
finale. Une collision r?pond 409 et annule toute la cr?ation ; aucun retry opaque.
Le POST n'est pas idempotent : r?p?ter un POST r?ussi cr?e une autre commande.

**Limites techniques propos?es :** maximum 100 colis par requ?te, champs texte
born?s et pages de 100 maximum pour borner les r?ponses et les traitements.

**Cycle propos?, non extrait du cahier des charges :**

```mermaid
stateDiagram-v2
    [*] --> EN_ATTENTE
    EN_ATTENTE --> EN_COURS
    EN_ATTENTE --> ANNULEE
    EN_COURS --> LIVREE
    EN_COURS --> ECHEC
```

Une demande du statut d?j? courant est idempotente. Les autres retours depuis
un ?tat terminal sont refus?s. Un ancien statut inconnu reste lisible mais ne
peut pas ?tre converti automatiquement. Les transitions verrouillent la ligne
commande dans leur transaction pour ?viter deux d?cisions concurrentes fond?es
sur un ancien statut. Ce cycle reste une proposition isol?e en Java, sans enum
SQL ni migration. Il ne d?clenche ni tourn?e ni livraison et n'atteste pas leur
r?alisation r?elle : la phase d'int?gration devra d?finir qui peut l'appliquer.

**Adresses :** le mod?le n'attribue pas d'adresse ? une coop?rative. Leur cr?ation
et leur lecture sont r?serv?es au point de contr?le d'administration (op?rateur
local en d?monstration). Aucun endpoint de modification/suppression n'est ajout? :
modifier une adresse partag?e changerait les commandes historiques. Cr?er une
nouvelle adresse permet de s?lectionner de nouvelles coordonn?es sans ce risque.
Latitude et longitude restent facultatives ensemble ; une seule coordonn?e est
refus?e. L'export Simulation exige les deux paires compl?tes, sinon 409.

**Dates :** maintien des `LocalDateTime` de V1, sans conversion de fuseau ou offset
invent?. `livraisonSouhaitee` utilise par exemple `2026-12-10T09:30:00`. Le fuseau
m?tier global reste ? valider ; aucune migration vers TIMESTAMPTZ n'a ?t? faite.

### Contrats des consommateurs examin?s

- `tournee/.../TourneeCommandeRequestDTO.java` : `commandeId`, `cooperativeId`,
  `poidsCharge`, `volumeCharge`. Utiliser les id et totaux retourn?s par Order.
- `simulation/.../SimulationCommandeRequestDTO.java` : m?mes quatre champs plus
  `origineLatitude`, `origineLongitude`, `destinationLatitude`, `destinationLongitude`.
  L'export `/simulation` reprend exactement ces huit noms et types num?riques.
- `cost-allocation/.../client/dto/TourneeCommandeDTO.java` : consommation depuis
  Tourn?e, pas d'appel direct ? Order ajout?.
- Delivery : POST `/deliveries` attend `commandeId` et `tourneeId`, et s?rialise
  les r?f?rences BigInt en cha?nes en r?ponse. Aucune API existante n'est modifi?e,
  aucun appel automatique n'est ajout?. L'idempotence et la synchronisation des
  statuts n?cessitent un contrat commun avant impl?mentation.

Les diagrammes ?voquent des ?v?nements m?tier ; aucun broker ou ?v?nement fictif
n'est pr?sent? comme impl?ment?. Les consommateurs ne sont pas modifi?s et aucun
parcours interservices de bout en bout n'est revendiqu?.

### P?rim?tre propos? pour la suite

- Utilisateurs : r?solution du `sub` Keycloak vers un utilisateur actif et sa
  coop?rative ; aucune API publique de choix libre du r?le ou du keycloakId.
- R?clamations : cr?ation et lecture pagin?e rattach?es ? une commande autoris?e,
  puis workflow de traitement ? valider.
- Factures : cr?ation depuis une commande autoris?e, coop?rative copi?e depuis
  la commande et non accept?e du client, unicit? par commande. La source du montant,
  les taxes et statuts de paiement doivent ?tre valid?s avant l'API.

Ces trois domaines conservent leurs entit?s/repositories, mais n'ont pas d'API
m?tier dans cette phase pour ne pas retarder le parcours principal.

### Exemples JSON

POST `/api/cooperatives` :

```json
{"nom":"DEMO Coop Rabat","ice":"DEMO-COOP-001","ville":"Rabat","statut":"DEMO"}
```

POST `/api/adresses` (cr?er deux adresses si souhait?) :

```json
{"libelle":"DEMO depot","ville":"Rabat","latitude":34.020882,"longitude":-6.841650}
```

POST `/api/commandes`, en rempla?ant les identifiants par ceux r?ellement obtenus :

```json
{
  "cooperativeId": 1,
  "adresseOrigineId": 1,
  "adresseDestinationId": 2,
  "colis": [
    {"designation":"DEMO colis A","poids":1.125,"volume":0.100},
    {"designation":"DEMO colis B","poids":2.250,"volume":0.025,"fragile":true}
  ]
}
```

La r?ponse 201 contient `poidsTotal: 3.375`, `volumeTotal: 0.125`, `statut: EN_ATTENTE`,
une r?f?rence `CMD-<UUID>`, les deux codes `COL-<UUID>`, les adresses et les colis.
L'en-t?te `Location` permet de relire le d?tail dans le m?me p?rim?tre coop?ratif.

PATCH `/api/commandes/{id}/statut?cooperativeId=1` :

```json
{"statut":"EN_COURS"}
```

Exemple d'erreur 409 :

```json
{"type":"about:blank","title":"Conflict","status":409,"detail":"Transition de statut interdite"}
```

`instance` peut ?tre ajout? par Spring. Les erreurs de validation exposent seulement
les noms des champs, jamais leurs valeurs rejet?es. Une erreur 500 contient un
`incidentId` et aucun d?tail technique de l'exception.

### Tests phase 2

`OrderCoopServiceApplicationTests.java` (30 tests phase 1) reste inchang?.
`CommandeServiceTests` teste les calculs, les bornes, l'acc?s centralis? et la
machine ? ?tats. `OrderCoopApiTests` utilise de vrais appels HTTP vers Tomcat et
PostgreSQL Testcontainers : parcours r?ussi, validation, champs interdits,
filtrage, transitions, OpenAPI, Swagger, Actuator et absence de fuite en 500.

Deux niveaux d'atomicit? sont v?rifi?s : rejet des colis invalides avant ?criture,
et collision SQL sur le deuxi?me code de colis apr?s insertion de la commande
et du premier colis, avec rollback complet. Aucun test n'est d?sactiv?.

## Phase 5 — utilisation locale de Spring Cloud

Sans profil, Eureka et Config Client sont désactivés. Pour intégrer les serveurs existants, démarrer server-config (8888), discovery (8761), puis Order avec les variables PowerShell ci-dessous, après avoir défini les identifiants de la base dédiée dans l’environnement du processus. Lancer le script Keycloak du service pour appliquer le mapper de sujet au client PKCE.

```powershell
$env:SPRING_PROFILES_ACTIVE='configserver,discovery'
$env:SERVER_PORT='8084'
$env:SPRING_DATASOURCE_URL='jdbc:postgresql://localhost:5435/order_coop'
$env:MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE='health'
$env:MANAGEMENT_ENDPOINT_HEALTH_SHOWDETAILS='never'
.\mvnw.cmd spring-boot:run
```

Adapter le port PostgreSQL à l’instance dédiée (5436 pour la démonstration). Les variables Spring standard priment sur les valeurs importées. Le dépôt Git externe a renvoyé uniquement application.yml pour order-coop-service/default à la révision 41fbb5e4. Il configure Eureka, open-in-view=false et une exposition Actuator plus large. Les paramètres locaux JWT, la base et le port ne figuraient pas dans cette réponse. Les règles HTTP refusent les endpoints Actuator autres que health. Pour tester la résolution locale via le registre :

```powershell
$r=Invoke-RestMethod http://localhost:8761/eureka/apps/ORDER-COOP-SERVICE -Headers @{Accept='application/json'}
$r.application.instance | Where-Object status -eq UP | ForEach-Object { Invoke-RestMethod $_.healthCheckUrl }
```

### Parcours REST

Chaque membre appelle GET /api/commandes/{id}/simulation?cooperativeId={coop} avec son JWT. L’orchestrateur transmet les deux exports autorisés comme éléments de commandes. Exemple PowerShell pour construire la requête complète avec deux réponses déjà désérialisées :

```powershell
$payload=@{reference="DEMO-$([guid]::NewGuid())";vehiculeId=$null;tourneeId=$null;prixCarburantParLitre=12.5;coutFixeParTrajet=150;commandes=@($exportA,$exportB)} | ConvertTo-Json -Depth 5
Invoke-RestMethod http://localhost:8085/api/simulations -Method Post -ContentType application/json -Body $payload
```

Les huit champs sont commandeId, cooperativeId, poidsCharge (kg), volumeCharge (m³), origineLatitude, origineLongitude, destinationLatitude et destinationLongitude. Une adresse sans coordonnées empêche l’export. La conversion POST /api/simulations/{id}/convertir-tournee attend dateDepart, avec referenceTournee, vehiculeId, affectationId et dateFin facultatifs. Simulation appelle Tournée, qui gère les arrêts et commandes. Soumettre POST /api/tournees/{id}/validations/soumettre, recueillir chaque décision via PATCH /api/validations-mutualisation/{id}/decider puis vérifier PLANIFIEE.

Calculer POST /api/repartitions-cout/tournee/{id}/calculer avec {"methode":"PRORATA_POIDS","recalculer":false}. Lire GET /api/repartitions-cout/tournee/{id} et GET /api/repartitions-cout/cooperative/{id} (page). Les méthodes alternatives sont PRORATA_VOLUME, PRORATA_MIXTE, EGALITAIRE et, via /personnalisee, PERSONNALISEE. Un recalcul explicite remplace les parts. Après un timeout de conversion ou de calcul, interroger les ressources créées avant toute nouvelle tentative. Pas de client métier sortant dans Order.

### Décisions en attente

Proposition à valider : consentement de chaque coopérative sur une sélection de commandes avec expiration, audience Order et permission limitée à l’export pour l’orchestrateur. Les rôles actuels restent MEMBRE_COOP, ADMIN_COOP, SERVICE_TECHNIQUE et PLATEFORME_ADMIN. La contrainte UNIQUE(tournee_id, commande_id) laisse une course entre affectations sur deux tournées. Le responsable Tournée doit arbitrer la sérialisation par commande. La facturation attend la règle de ventilation des parts agrégées et la devise.

La décision RabbitMQ, les routing keys et les garanties de traitement sont décrites dans [ADR 008](docs/ADR-008-rabbitmq.md).

## Phase 6 — import, dossiers et suivi

Modèles téléchargeables dans [examples/commandes.csv](examples/commandes.csv) et [examples/commandes.xlsx](examples/commandes.xlsx). Remplacer les deux identifiants d’adresse par ceux du référentiel autorisé. Le fichier ne contient pas de coopérative : le rattachement actif du membre ou de l’administrateur de coopérative détermine le propriétaire. Une identité plateforme sans rattachement ne peut pas importer pour le compte d’un tiers.

```powershell
curl.exe -H "Authorization: Bearer $env:ORDER_TOKEN" -F "fichier=@examples/commandes.xlsx" "http://localhost:8084/api/imports/commandes?format=xlsx"
```

CSV UTF-8 sans BOM, séparateur virgule ; XLSX avec une feuille, cellules texte ou numériques, booléens true/false, aucune formule. Utiliser des cellules texte pour les références ayant des zéros initiaux. L’en-tête et son ordre sont obligatoires. Une ligne décrit un colis. Les références commande/colis acceptent lettres ASCII, chiffres, point, tiret et souligné, maximum 80 caractères. Les adresses doivent être identiques dans le groupe. Limites : 1 Mio par fichier, 1000 lignes de données, 100 colis par commande, archive décompressée 4 Mio. Poids strictement positif en kg, volume physique positif ou nul en m³, trois décimales maximum. Les valeurs de deux formats doivent avoir la même représentation textuelle pour être reconnues comme une répétition.

Toute erreur annule le fichier entier. Le ProblemDetail indique la première ligne ou le groupe en erreur (numéro d’enregistrement logique en CSV). Une référence déjà importée à contenu identique restitue l’identifiant initial avec created=false, même si les lignes sont réordonnées. Une modification de contenu sous la même clé répond 409. La contrainte PostgreSQL coopérative + clé externe protège les imports concurrents. Une réponse perdue peut être récupérée en renvoyant le fichier identique.

Les endpoints, preuves et décisions sont dans [CDC-COVERAGE.md](CDC-COVERAGE.md). Les listes de factures et réclamations utilisent page et size ; le filtre de réclamation est statut. Les membres utilisent leur rattachement en base. Un administrateur plateforme sélectionne cooperativeId pour les lectures. Pour traiter une réclamation, envoyer par exemple {"statut":"RESOLUE"} avec le rôle administrateur de la coopérative ou plateforme.

Configurer ORDER_COOP_GEO_ENDPOINT avec l’URL /search d’une instance privée Nominatim compatible OpenStreetMap et ORDER_COOP_GEO_TIMEOUT avec une durée ISO (défaut PT3S). Sans fournisseur, le service renvoie 503 ; sans résultat, 404. L’endpoint retourne une suggestion et ne modifie pas une adresse existante. Réservé aux administrateurs. Afficher l’attribution « © OpenStreetMap contributors » et celle du fournisseur lors de la présentation. Le service public Nominatim limite le débit à une requête/seconde, demande identification et cache, et exclut les données personnelles ou confidentielles : il est bloqué pour ces recherches d’adresses clients. Voir https://operations.osmfoundation.org/policies/nominatim/ .

## Phase 7 — accès via Gateway

La passerelle écoute sur 8080 et résout Order dans Eureka. Pour reproduire le démarrage PostgreSQL sur 5436, définir ORDER_COOP_DB_PORT=5436 avec ORDER_COOP_DB_USERNAME et ORDER_COOP_DB_PASSWORD, ou fournir les trois variables SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME et SPRING_DATASOURCE_PASSWORD. Le Compose historique conserve son défaut 5435. Le profil discovery enregistre Order sous son nom logique ; configserver reste facultatif.

[Procédure complète, ports et matrice RBAC](../api-gateway/README.md) · [Résultats HTTP de la démonstration](../api-gateway/HANDOVER.md)

## Phase 8 — RabbitMQ

Le profil autonome écrit les événements dans PostgreSQL sans tenter de les publier. Activer le profil events pour lancer le publisher et les deux listeners. Associer discovery à events pour utiliser Gateway. Configurer Database, Keycloak et Eureka comme en phase 7. V3 est additive et les données historiques ne sont pas rejouées.

Avec un broker partagé, définir ORDER_RABBIT_HOST, ORDER_RABBIT_PORT (défaut 5672), ORDER_RABBIT_VHOST (défaut /), ORDER_RABBIT_USER et ORDER_RABBIT_PASSWORD. Pour un poste sans broker, depuis le répertoire du service :

```powershell
$credential = Get-Credential -Message 'Identité RabbitMQ locale à créer sur volume neuf ou identité existante'
$env:ORDER_RABBIT_USER = $credential.UserName
$env:ORDER_RABBIT_PASSWORD = $credential.GetNetworkCredential().Password
$env:ORDER_RABBIT_HOST = '127.0.0.1'
$env:ORDER_RABBIT_PORT = '5673'
docker compose -f compose.rabbit.yaml up -d
$env:SPRING_PROFILES_ACTIVE = 'discovery,events'
.\mvnw.cmd spring-boot:run
```

Management est disponible sur http://127.0.0.1:15673 ; ORDER_RABBIT_UI_PORT permet de changer ce port. Les identifiants d’initialisation sont utilisés sur un volume neuf. Conserver ce volume au redémarrage. L’Actuator health du profil events inclut RabbitMQ. Le profil autonome exclut cet indicateur pour rester opérationnel sans broker.

Simulation doit lier sa queue durable à order.created sur cooplogistics.events. Pour une démonstration sans Simulation, créer explicitement une queue durable demo.phase8.simulation et son binding depuis Management. Vérifier state, attempts et last_error dans order_outbox. Une route absente donne UNROUTED et PENDING ; après la création du binding, le publisher reprend automatiquement. Les DLQ sont inspectables depuis le même écran.

Le GET /api/commandes/{id}/suivi conserve son contrôle coopératif et ajoute livraisonId et derniereSynchronisation. tourneeId et statutLivraison sont alimentés par la projection PostgreSQL. Les contrats JSON et les règles de reprise se trouvent dans [ADR 008](docs/ADR-008-rabbitmq.md).

## Phase 9 — documents et synthèse

Sous /api, POST et GET reclamations/{id}/justificatifs déposent (champ multipart fichier) et listent les pièces ; GET reclamations/{id}/justificatifs/{uuid} télécharge les octets en pièce jointe. Limite 1 Mio, PDF/JPEG/PNG lus par un parseur. Le stockage local privé utilise PostgreSQL via JustificatifStorage : contenu et métadonnées partagent la transaction. Les noms clients ne deviennent jamais des chemins. Le contrôle de format ne remplace pas un antivirus.

PATCH reclamations/{id}/statut accepte statut et motif (requis pour REJETEE, facultatif pour RESOLUE pour compatibilité). GET reclamations/{id}/decision retourne la trace des nouvelles décisions. GET factures/{id}/document fournit un export JSON de la facture enregistrée ; GET factures/synthese agrège les dernières révisions de parts finalisées par devise ; GET factures/ventilation/{tourneeId} prévisualise le prorata MAD sur les poids des commandes rattachées. Une part absente donne 404, une commande déjà facturée ou une part ambiguë donne 409.

GET commandes/{id}/documents-livraison lit les preuves existantes de Delivery après vérification de la coopérative et du couple commande/tournée. Configurer DELIVERY_INTERNAL_URI pour le service interne (défaut http://127.0.0.1:8094). Les URL signées restent gérées par Delivery ; Order renvoie une réponse sans cache.
