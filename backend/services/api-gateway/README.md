# Passerelle HTTP locale CoopLogistics

Java 21, Spring Boot 4.1.2, Spring Cloud 2025.1.4, WebFlux. Le registre Eureka fournit les instances. La passerelle ne possède pas de base métier. Redis conserve seulement un compteur temporaire par sujet JWT.

## Démarrage

À partir de backend/services, dans des terminaux PowerShell distincts :

1. Lancer le service existant : `cd discovery; .\mvnw.cmd spring-boot:run`. Si le port 8761 est déjà utilisé par Eureka, réutiliser cette instance.
2. Dans `order-coop-service`, exécuter `.\scripts\start-keycloak.ps1` pour le realm local. PostgreSQL doit déjà écouter sur le port choisi, avec une base dédiée. Pour le poste configuré sur 5436, utiliser les commandes suivantes. Le compte PostgreSQL est demandé par Windows. Remplacer le nom de base si le collègue utilise une autre base dédiée.

```powershell
$credential = Get-Credential -Message 'Compte PostgreSQL de la base order_coop'
$env:SPRING_DATASOURCE_USERNAME = $credential.UserName
$env:SPRING_DATASOURCE_PASSWORD = $credential.GetNetworkCredential().Password
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://127.0.0.1:5436/order_coop'
$env:SPRING_PROFILES_ACTIVE = 'discovery'
.\mvnw.cmd spring-boot:run
```

Le profil autonome Order ne publie pas son instance. Le port HTTP Order est configurable via PORT (défaut 8084). En configuration locale, ORDER_COOP_DB_PORT configure aussi le port de l’URL par défaut (5435 pour le Compose Order historique). Une URL explicite SPRING_DATASOURCE_URL prévaut. Ne pas démarrer un second serveur sur le même port. Les migrations restent sous la responsabilité d’Order.

3. Dans `api-gateway`, démarrer Redis puis Gateway :

```powershell
docker compose -f compose.redis.yaml up -d
.\mvnw.cmd clean verify
java -jar target/api-gateway-0.0.1-SNAPSHOT.jar
```

| Variable | Valeur par défaut ou usage |
|---|---|
| GATEWAY_PORT / GATEWAY_BIND | 8080 / 127.0.0.1 |
| EUREKA_URL | http://localhost:8761/eureka/ |
| KEYCLOAK_ISSUER_URI / ORDER_COOP_JWT_AUDIENCE | http://localhost:8180/realms/cooplogistics / order-coop-api |
| GATEWAY_REDIS_URL | redis://127.0.0.1:6387 ; si GATEWAY_REDIS_PORT est changé dans Compose, adapter aussi cette URL |
| GATEWAY_QUOTA / GATEWAY_WINDOW_SECONDS | 60 requêtes par sujet et par fenêtre de 60 secondes ; mêmes réglages sur toutes les instances |
| DELIVERY_INTERNAL_URI | http://127.0.0.1:8094 |
| GATEWAY_CORS_ORIGINS | Origines exactes séparées par virgule ; vide par défaut |
| CONFIG_SERVER_URL | http://localhost:8888 (import optionnel dans le profil configserver) |

## Routage et autorisations

Les chemins sont transmis sans réécriture. Les GET publics se limitent à /actuator/health. Swagger, Eureka, Config Server, Actuator interne et les chemins ou méthodes non listés sont refusés. Les clients métiers passent un access token Bearer obtenu auprès de Keycloak. Gateway valide signature, issuer, dates et audience, lit les rôles du realm et transmet le même header Authorization à Order. Order vérifie ensuite l’identité active et la propriété des données. CSRF désactivé pour cette API stateless, sans authentification par cookie. La passerelle ne sécurise pas un accès direct aux serveurs internes.

| Cible | Routes / méthodes autorisées |
|---|---|
| lb://order-coop-service | MEMBRE_COOP, ADMIN_COOP et PLATEFORME_ADMIN : GET collections/détails commandes, coopératives, factures, réclamations ; GET commande/{id}/suivi ou /simulation sous /api/commandes ; POST /api/commandes, /api/reclamations, /api/imports/commandes ; PUT /api/commandes/{id}/creneaux. Order peut restreindre davantage. |
| Même cible, administration | ADMIN_COOP et PLATEFORME_ADMIN : GET collection/détail adresses et géocodage, POST adresses, PUT coopérative, PATCH statut de commande ou de réclamation. POST /api/cooperatives : PLATEFORME_ADMIN seul. |
| Même cible, compte SERVICE_TECHNIQUE | GET /api/commandes, /api/commandes/{id}, /api/commandes/{id}/simulation seulement, dans le périmètre de sa coopérative. Ce plafond s’applique même si un rôle utilisateur est également présent. |
| lb://chauffeur-service | /api/chauffeurs et /api/disponibilites : accès externe fermé |
| lb://vehicule | /api/vehicules, /api/affectations et /api/maintenances : fermé |
| lb://tournee | /api/tournees et /api/validations-mutualisation : fermé |
| lb://simulation-service | /api/simulations : fermé |
| lb://cost-allocation | /api/repartitions-cout : fermé |
| DELIVERY_INTERNAL_URI | /deliveries, /tracking/tournees, /notifications/me : CHAUFFEUR (ses ressources seulement, contrôlé par delivery-service), ADMIN_COOP et PLATEFORME_ADMIN ; affectation et création réservées aux administrateurs ; MEMBRE_COOP : notifications seulement |

Une autorisation d’ouverture par méthode et un contrôle de propriété côté service sont nécessaires pour les cinq cibles encore fermées. L’auto-publication par découverte est désactivée.

## Quota et erreurs

Le script Lua exécute compteur et expiration atomiquement dans Redis. La première requête autorisée ouvre la fenêtre. Un dépassement répond 429 avec Retry-After. Si Redis ne répond pas, les requêtes métier reçoivent 503 avant tout transfert. La santé et les refus 401/403 sont en dehors de ce quota. Un quota n’est donc pas une protection contre un flot de JWT invalides. Délai Redis 1 s (budget de filtre 2 s), connexion amont 2 s et réponse 8 s. Pas de filtre Retry ; retry LoadBalancer désactivé. X-Correlation-ID est validé ou généré et ajouté à la requête et à la réponse.

## Vérification rapide

```powershell
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
Invoke-RestMethod http://127.0.0.1:8761/eureka/apps/ORDER-COOP-SERVICE -Headers @{Accept='application/json'}
curl.exe -i http://127.0.0.1:8080/api/commandes
curl.exe -H "Authorization: Bearer $env:ORDER_TOKEN" "http://127.0.0.1:8080/api/commandes?cooperativeId=$env:DEMO_COOP_ID"
curl.exe -H "Authorization: Bearer $env:ORDER_TOKEN" -F "fichier=@../order-coop-service/examples/commandes.csv" "http://127.0.0.1:8080/api/imports/commandes?format=csv"
```

Pour XLSX, utiliser commandes.xlsx et format=xlsx. Les deux identifiants d’adresse du modèle doivent exister dans la base dédiée. Le sujet du jeton doit correspondre à un utilisateur actif et rattaché.
