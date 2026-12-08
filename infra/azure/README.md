# Flux de données Azure : CoopLogistics

## Rôle
Extraction nocturne des données AWS RDS (schémas order, fleet, routing)
vers Azure Blob Storage (format Parquet), avant transfert vers Google Cloud Storage.

## Composants
| Ressource | Nom | Rôle |
|---|---|---|
| Groupe de ressources | rg-cooplogistics-data | Regroupe les ressources (France Central) |
| Blob Storage | stcooplogisticsdata | Conteneurs raw, staging, archive |
| Data Factory | adf-cooplogistics | Pipelines d'extraction |
| Key Vault | kv-cooplogistics | Secrets (RDS, GCP) |

## Pipelines
- `pl_test_blob` : test CSV vers Parquet
- `pl_extract_to_blob` : boucle paramétrée sur la liste des tables, sortie
  `raw/<schema>/<table>/<année>/<mois>/<jour>/`

## Sécurité
- Identité managée pour l'accès Blob et Key Vault
- Aucun accès public au stockage, TLS 1.2 minimum
- Aucun secret dans le dépôt
- Alerte e-mail en cas d'échec de pipeline

## Dossiers
- `adf/` : export JSON d'Azure Data Factory
- `terraform/` : infrastructure as code

## Déploiement
    export TF_VAR_subscription_id=<ID abonnement>
    cd terraform && terraform init && terraform plan

## État
- [x] Ressources, pipeline paramétré, alerte
- [ ] Connexion PostgreSQL (attente accès réseau AWS)
- [ ] Transfert vers GCS (attente méthode GCP)

## Tables extraites par pl_extract_to_blob (23)
| Schéma | Tables |
|---|---|
| order | cooperative, utilisateur, adresse, commande, colis, facture, reclamation |
| fleet | vehicule, chauffeur, affectation_vehicule, disponibilite, maintenance |
| routing | tournee, arret, tournee_commande, repartition_cout, simulation, validation_mutualisation |
| delivery | livraison, preuve_livraison, incident, position_gps, notification |

## Source et format de sortie
- Source actuelle : CSV synthétiques conformes aux MCD, dans `raw/source/<table>/` (pas de base de production).
- Sortie : `raw/<schema>/<table>/<année>/<mois>/<jour>/<table>.parquet`.
- Les colonnes sont en texte (CSV vers Parquet sans schéma importé) : prévoir un `CAST` côté dbt.
- Dossiers à ignorer pour le transfert : `source/` et `test/`.

## Planification
- Trigger `tr_nightly_0200` : tous les jours à 02h00 (heure du Maroc), actuellement arrêté.
- Chaque exécution crée un nouveau dossier daté : lire le dernier dossier ou dédupliquer dans dbt.

## Cycle de vie du conteneur raw
- Passage en niveau Cool après 30 jours.
- Suppression après 90 jours (depuis la dernière modification).
- La règle s'applique à tout le conteneur `raw/`, y compris `source/`.

## Transfert vers GCP
- Lecture par SAS sur le conteneur `raw` : permissions `rl`, HTTPS uniquement, politique `gcp-read`.
- Date d'expiration du SAS : 2027-03-08 (renouvellement à prévoir avant cette date).
- Le SAS est transmis en privé et n'est jamais stocké dans le dépôt.
