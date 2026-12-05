# Phase 7 — passation

Base de travail feat/order-coop-api à c705f42. La consultation de origin/main (d7e655e) a identifié la fusion d’Order puis une intégration **RabbitMQ** dans Delivery. Aucun module Gateway ni service Redis CoopLogistics n’y a été trouvé. Le Compose Redis de ce module est indépendant du Compose d’équipe.

## Environnement et preuves

- Java 21.0.9, Spring Boot 4.1.2, Spring Cloud 2025.1.4 et Maven 3.10.0. La passerelle utilise un registre Eureka existant et le realm cooplogistics.
- Les conteneurs PostgreSQL sur 5436 et Keycloak sur 8180 étaient déjà actifs. L’instance Order du développeur écoutait sur 8084. Pour éviter toute modification de ses données, la démonstration a utilisé la nouvelle base phase7_gateway_demo sur 5436 et une instance Order sur 18084. Le registre a retourné ORDER-COOP-SERVICE, UP, healthCheckUrl=http://localhost:18084/actuator/health.
- Gateway écoutait sur 8080. Son URL lb://order-coop-service ne contient pas le port 18084. Deux utilisateurs PKCE de coopératives distinctes ont créé des commandes via les imports. Order a validé le bearer transmis et appliqué ses contrôles en base.
- HTTP réels : santé 200 ; absence de JWT et JWT invalide 401 ; membre créant une coopérative 403 ; import CSV 200, lecture de la commande 1 par sa coopérative 200 ; import XLSX 200, lecture de la commande 2 par sa coopérative 200 ; lecture de la commande 1 avec le membre de la coopérative 2 : 404.
- Quota de démonstration 8 par 20 secondes : 429 et Retry-After: 18. Le header X-Correlation-ID a été retourné pour les succès et les refus. Le quota de configuration standard est 60 par minute. Redis de démonstration suspendu : 503 ; Redis rétabli, instance Order de démonstration arrêtée : 503.
- Tests automatiques Gateway : trois tests HTTP sur port aléatoire, avec décodeur JWT simulé et Eureka désactivé, pour l’absence de bearer, les routes internes et le plafond du compte technique. Les 80 tests Order incluent PostgreSQL Testcontainers. Aucun test ne nécessite de modifier V1/V2.
- À la fin des essais, les processus Eureka, Gateway et Order lancés pour cette démonstration ont été arrêtés. La base de démonstration a été conservée. Redis dédié est disponible sur 6387. Le redémarrage standard sur 8084 est décrit dans le README.

## Décisions attendues

Valider avec chaque responsable les rôles, les méthodes et la propriété des ressources avant ouverture de ses routes. L’exposition publique de Delivery, du parc véhicule, des données chauffeur, des tournées, simulations et répartitions est fermée par la règle de refus par défaut. Aucun consommateur externe ne doit disposer d’un accès direct aux services internes dans l’environnement cible.

Les futurs événements restent OrderCreated, RouteAssigned, DeliveryStatusChanged et CostAllocationFinalized. Avant Kafka, convenir avec Delivery du transport et de l’émetteur de référence pour éviter une double consommation avec RabbitMQ. L’outbox transactionnelle, la clé de partition, la version du schéma, la déduplication par eventId et la projection du suivi doivent être traitées ensemble dans la phase dédiée.
