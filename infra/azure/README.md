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
