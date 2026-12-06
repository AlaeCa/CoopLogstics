# Couverture métier Order & Coop

Référentiel de travail : périmètre demandé, diagramme 01_Commandes_Cooperatives et document project_context_collaborative_transport_pooling_platform. Les hypothèses ci-dessous demandent validation métier.

| Exigence | État et endpoint | Preuve | Reste et dépendance |
|---|---|---|---|
| Coopératives et commandes avec colis | CRUD partiel coopératives, création et lecture /api/commandes, statut | OrderCoopApiTests | Delivery possède les transitions de livraison |
| Import CSV/Excel | POST /api/imports/commandes?format=csv ou xlsx, fichier multipart | importsAreAtomicAndIdempotent, ImportTemplatesTests | Rapport synchrone, première erreur bloquante numérotée |
| Poids, volume et contraintes | Colis fragile/périssable, kg et volume physique déclaré en m³, totaux serveur | createsDetailsAndExactServerTotals, importsAreAtomicAndIdempotent | Dimensions et formule de poids volumétrique sans règle identifiée. Simulation doit accepter une future version des contraintes |
| Créneaux | PUT /api/commandes/{id}/creneaux ; lecture via /suivi | claimsInvoicesAndWindowsRespectOwnership | Proposition : deux intervalles ordonnés, offset obligatoire, collecte terminée avant livraison. PostgreSQL conserve les instants ; livraisonSouhaitee historique reste locale |
| Adresse géocodée | GET /api/adresses/{id}/geocodage propose un résultat ; création d’adresse avec GPS déjà disponible | GeocodingTests, tests d’export sans GPS | Confirmation humaine avant création ; propriété des adresses V1 et visibilité inter-coop à arbitrer |
| Mutualisation et répartition | GET /api/commandes/{id}/simulation ; 8 champs | exportsExactSimulationContract, démonstration phase 5 | Simulation, Tournée et Cost Allocation propriétaires des calculs |
| Facturation | GET /api/factures et /{id}, isolation sur la coop de facture ET de commande | claimsInvoicesAndWindowsRespectOwnership | Devise absente de V1, renvoyée null ; aucune émission automatique |
| Réclamations | POST /api/reclamations, GET collection ou /{id}, PATCH /{id}/statut | claimsInvoicesAndWindowsRespectOwnership | Cycle proposé OUVERTE → RESOLUE ou REJETEE. Statuts historiques consultables. Justificatifs privés et décision consultables (phase 9) |
| Suivi consolidé | GET /api/commandes/{id}/suivi expose référence, statut Order, créneaux ; tournée et livraison inconnues = null | claimsInvoicesAndWindowsRespectOwnership | RouteAssigned et DeliveryStatusChanged alimentent la projection transactionnelle ; aucune source de positions GPS validée |
| Sécurité et intégration | JWT, RBAC, Eureka/Config, REST | suites phase 3–5, HANDOVER | Gateway validée ; RabbitMQ Order intégré en phase 8 |

## Proposition pour les factures

Cost Allocation retourne une part par couple tournée–coopérative. V1 autorise une seule facture par commande et ne conserve ni devise ni révision de part. Avant émission, obtenir une part **finalisée**, sa devise ISO 4217, ses unités monétaires mineures, son identifiant stable et sa révision. Figer aussi les commandes concernées et leurs poids. Proposer une ventilation interne proportionnelle aux poids facturables ; en cas de somme nulle suspendre l’émission et demander une règle. Confirmer cette clé même lorsque la part a été calculée selon le volume ou une méthode personnalisée.

Travailler en unités monétaires mineures entières. Attribuer à chaque commande la partie entière de sa quote-part puis distribuer les unités restantes par reste décroissant, avec commandeId croissant en cas d’égalité. Vérifier somme et appartenance avant écriture. Rendre l’émission atomique et unique par part finalisée/révision et commande. Un recalcul de brouillon remplace le brouillon. Après émission, passer par un ajustement ou un avoir traçable avant toute nouvelle facturation. La règle et la relation part–factures restent à approuver, notamment si une commande participe à plusieurs tournées.

## Contrats futurs

Conserver l’export Simulation v1. Proposer une v2 avec indicateurs fragile/périssable, créneaux en instants explicites et unités documentées. Le planificateur décide du respect des contraintes. Voir [ADR 008](docs/ADR-008-rabbitmq.md) pour les contrats RabbitMQ et les producteurs manquants. Un lien de justificatif devra vérifier l’appartenance de la réclamation à chaque lecture, contrôler taille, type réel et analyse antivirus, et utiliser un identifiant d’objet serveur privé. Aucun accès aux objets n’est publié.

## Phase 8

| Fonction | État | Preuve / dépendance |
|---|---|---|
| OrderCreated | Outbox V3 atomique pour POST et imports, publication confirmée et routée | OrderCoopApiTests et EventWorkflowTests ; binding Simulation à fournir |
| RouteAssigned / DeliveryStatusChanged | Consommation, déduplication, DLQ et suivi isolé | EventWorkflowTests ; Tournée doit publier, Delivery possède le publisher |
| CostAllocationFinalized | Contrat proposé et table de réception future | Déclencheur de finalisation, devise et révisions à valider ; aucune facture générée |


## Phase 9

| Exigence | Fonction et preuve | Dépendance restante |
|---|---|---|
| Ventilation, factures et synthèse | Lecture seule, MAD au prorata du poids, centimes par plus forts restes ; BillingPreviewTests, OrderCoopApiTests | Valider devise, poids figés à la finalisation, ajustements et format légal |
| Justificatifs et décisions | Stockage transactionnel et auteur/date/motif ; privateDocumentsAreAtomic, ClaimFormatTests | Rétention, antivirus et nettoyage compensatoire du futur adaptateur S3 |
| Suivi et bons | États terminaux protégés, changement de tournée, preuves photo/signature ; EventWorkflowTests et DeliveryDocumentsTests | Delivery ne fournit pas de bon PDF signé |
| Transport | Proposition Simulation v2 : huit champs v1 plus contraintes.colisFragile et colisPerissable (au moins un), collecteDebut, collecteFin, livraisonDebut et livraisonFin (ISO 8601 avec offset ou null). Export v1 préservé ; GeocodingTests | Valider le contrat avant publication |