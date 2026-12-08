# Générateur de données synthétiques

Génère 23 tables CSV conformes aux MCD CoopLogistics (environ 6 500 lignes).
Aucune donnée réelle : les colonnes sensibles sont remplacées par des hachages.
La graine aléatoire est fixe, donc les données sont reproductibles.

## Utilisation
    python3 generate_data.py demo_data

Aucune dépendance : le script utilise uniquement la bibliothèque standard de Python.

## Envoi vers Azure Blob
    for f in demo_data/*.csv; do
      t=$(basename "$f" .csv)
      az storage blob upload --account-name stcooplogisticsdata --container-name raw \
        --name source/$t/$t.csv --file "$f" --auth-mode login --overwrite
    done

Le fichier `tables.json` généré contient la liste à coller dans le paramètre `tables`
du pipeline `pl_extract_to_blob`.
