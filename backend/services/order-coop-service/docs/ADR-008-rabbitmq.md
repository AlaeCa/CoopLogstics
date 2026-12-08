# ADR 008 — Événements métier sur RabbitMQ

Décision acceptée par l’équipe. À partir de la phase 8, RabbitMQ est le transport commun. Delivery possède déjà des bindings, des schémas et des messages en production de code dans la PR #11 (104e798, intégrée à origin/main). La proposition Kafka antérieure est remplacée. Les appels REST synchrones, en particulier Simulation → Tournée et Cost Allocation → Tournée, continuent à servir leurs parcours existants.

## Topologie et responsabilités

Les exchanges durables **cooplogistics.events** et **cooplogistics.dlx** sont de type topic. Une queue par abonné permet à Delivery et Order de recevoir le même événement. Déclarations compatibles et répétables sur le même vhost.

| Clé | Producteur de référence | Abonné et contrat |
|---|---|---|
| order.created | Order, outbox | Simulation doit déclarer sa propre queue durable. Exemple v1 ci-dessous. Sans binding l’outbox reste PENDING. La queue demo.phase8.simulation remplace uniquement l’abonné absent pendant la démo. |
| route.assigned | Tournée, producteur à réaliser | Delivery consomme delivery-service.route-assigned, Order consomme order-coop-service.route-assigned. Contrat Delivery : eventId texte non vide, tourneeId et commandeIds[] positifs. Order accepte nombres entiers et chaînes décimales, au plus 1 000 commandes. Recommandation compatible : UUID, eventType=RouteAssigned, schemaVersion=1, occurredAt UTC et révision monotone par commande à convenir. |
| delivery.status.changed | Delivery | Queue order-coop-service.delivery-status. Corps plat avec eventId UUID, occurredAt ISO UTC, livraisonId numérique, commandeId et tourneeId en chaînes décimales, ancienStatut et nouveauStatut parmi EN_ATTENTE, EN_COURS, LIVREE, ECHEC. Aucune version ni eventType dans les messages actuels. Le routing key sélectionne le contrat. |
| delivery.completed | Delivery | Message additionnel pour LIVREE avec dateLivraison. Order utilise déjà delivery.status.changed ; pas de second traitement. |
| cost.allocation.finalized (proposition) | Cost Allocation, producteur à réaliser | Proposition : eventId, eventType, schemaVersion, occurredAt, sourceId stable, revision croissante, tourneeId, cooperativeId, montant décimal exact et devise ISO explicite. Table order_finalized_share préparée. Abonnement à activer après validation du contrat et du moment de finalisation. |

```json
{"eventId":"487badab-0e6a-4446-8a72-a9d41f5f1283","eventType":"OrderCreated","schemaVersion":1,"occurredAt":"2026-12-05T10:00:00Z","commandeId":"42","cooperativeId":"7","poidsKg":"10.500","volumeM3":"0.250"}
```

Les données nominatives, JWT et identifiants de connexion ne font pas partie du contrat. Les deux queues Order ont chacune une DLQ durable nommée comme la queue plus .dlq, liée à cooplogistics.dlx par une clé privée terminée en .dead. Cela évite qu’une erreur Order arrive aussi dans la DLQ Delivery, liée à route.assigned.

## Livraison, ordre et reprises

- PostgreSQL écrit commande, colis et événement dans une transaction commune, également pour les imports. Chaque nouvelle commande dispose d’un seul OrderCreated. Pas de rattrapage implicite des commandes antérieures à V3.
- Le publisher verrouille une ligne éligible avec FOR UPDATE SKIP LOCKED. Il envoie un message JSON persistant et mandatory, avec messageId égal à eventId. Seuls un confirm positif et l’absence de basic.return autorisent PUBLISHED. Un confirm prouve le routage vers **au moins une queue**, pas la consommation par Simulation. Backoff exponentiel plafonné à 300 secondes. Surveiller âge et nombre de PENDING et last_error.
- Une coupure entre confirm du broker et commit SQL peut provoquer une deuxième livraison. Les consommateurs doivent conserver (consommateur,eventId) durablement. Order conserve aussi l’empreinte du JSON canonique et refuse la réutilisation du même identifiant avec un contenu différent.
- Le listener valide le message et verrouille les commandes en ordre croissant. La projection et la déduplication sont validées ensemble avant l’ACK du conteneur Spring. En cas d’erreur : deux nouvelles tentatives (300 puis 600 ms), puis rejet sans requeue et DLQ. Examiner la cause en DLQ avant toute réémission ; ne pas réinjecter automatiquement.
- Une route historique sans date peut initialiser une projection ou confirmer la même tournée. Un conflit non daté est rejeté. Un changement de livraison plus ancien est ignoré, un conflit de même date est rejeté. Une livraison peut arriver avant la route. Les dates ne remplacent pas une révision fiable en cas de dérive d’horloges. Pour les producteurs : conserver eventId sur retry et convenir de révisions par agrégat.
- Le suivi local n’écrit pas le statut Order à partir de Delivery. Il expose séparément la livraison, la tournée et l’instant de synchronisation de la projection. La lecture passe toujours par la vérification d’appartenance.
- Les files et l’outbox nécessiteront une politique de rétention coordonnée : supprimer prématurément des clés d’idempotence rend un rejeu dangereux.

## Écart avec Delivery et infrastructure

PR #11 : amqplib 0.10.9, @types/amqplib ^0.10.8 et Zod 4.6.7. Delivery effectue jusqu’à dix tentatives initiales de connexion espacées de trois secondes, prefetch 10, ACK après createMany avec skipDuplicates et unicité (commandeId,tourneeId). Une erreur de consommation est immédiatement rejetée vers delivery-service.route-assigned.dlq. Son publisher utilise un channel ordinaire et persistent=true, sans outbox ni publisher confirms ; Delivery doit traiter la fenêtre entre mise à jour SQL et publication. Aucun producteur RabbitMQ identifié dans Tournée, Simulation ou Cost Allocation à origin/main 6c762d4.

Le Compose commun sur origin/main utilise rabbitmq:4-management, un volume et les ports configurables 5672/15672 ; le tag ne fixe pas le patch, et ses publications ne se limitent pas à la boucle locale. Le Compose optionnel d’Order fixe 4.1.4-management, le healthcheck et un volume local, et lie les ports à 127.0.0.1. Utiliser le broker d’équipe lorsqu’il est disponible. Prévoir des permissions par identité sur le vhost : seuls les producteurs propriétaires doivent pouvoir écrire sur leurs clés. Les rôles JWT des utilisateurs HTTP ne constituent pas des permissions AMQP.
