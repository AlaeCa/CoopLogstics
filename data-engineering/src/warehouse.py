
import pandas as pd
from pathlib import Path

PROJECT_ROOT = Path(__file__).resolve().parents[2]
DATA_DIR = PROJECT_ROOT / "data-engineering" / "output"
WAREHOUSE_DIR = PROJECT_ROOT / "data-engineering" / "warehouse"


def load_parquet(table_name):
    return pd.read_parquet(DATA_DIR / f"{table_name}.parquet")


def build_fact_livraison():

    print("\n========== BUILD FACT LIVRAISON ==========")

    livraison = load_parquet("livraison")
    commande = load_parquet("commande")
    tournee = load_parquet("tournee")

    vehicule = load_parquet("vehicule")
    chauffeur = load_parquet("chauffeur")

    # Jointure livraison + commande
    fact = livraison.merge(
        commande,
        left_on="commande_id",
        right_on="id",
        how="left",
        suffixes=("", "_commande")
    )

    # Jointure avec tournée
    fact = fact.merge(
        tournee,
        left_on="tournee_id",
        right_on="id",
        how="left",
        suffixes=("", "_tournee")
    )

    # Jointure avec véhicule
    fact = fact.merge(
        vehicule,
        left_on="vehicule_id",
        right_on="id",
        how="left",
        suffixes=("", "_vehicule")
    )

    # Jointure avec chauffeur
    fact = fact.merge(
        chauffeur,
        left_on="chauffeur_id",
        right_on="id",
        how="left",
        suffixes=("", "_chauffeur")
    )

    # Sélection des colonnes analytiques
    columns = [
        "id",
        "commande_id",
        "tournee_id",
        "cooperative_id",
        "vehicule_id",
        "chauffeur_id",
        "statut",
        "date_livraison",
        "poids_total",
        "volume_total",
        "distance_totale",
        "cout_total",
        "date_depart",
        "date_fin"
    ]

    fact = fact[columns]

    WAREHOUSE_DIR.mkdir(parents=True, exist_ok=True)

    output_file = WAREHOUSE_DIR / "fact_livraison.parquet"

    fact.to_parquet(output_file, index=False)

    print("Nombre de lignes :", len(fact))
    print("Nombre de colonnes :", len(fact.columns))
    print("Fichier créé :", output_file)

    print("\nAperçu :")
    print(fact.head())


def build_dimensions():

    print("\n========== BUILD DIMENSIONS ==========")

    WAREHOUSE_DIR.mkdir(parents=True, exist_ok=True)

    # Dimension Cooperative
    cooperative = load_parquet("cooperative")

    dim_cooperative = cooperative[
        ["id", "code", "ville", "statut"]
    ].copy()

    dim_cooperative.to_parquet(
        WAREHOUSE_DIR / "dim_cooperative.parquet",
        index=False
    )

    # Dimension Vehicule
    vehicule = load_parquet("vehicule")

    dim_vehicule = vehicule[
        [
            "id",
            "type",
            "capacite_kg",
            "capacite_m3",
            "statut",
            "consommation"
        ]
    ].copy()

    dim_vehicule.to_parquet(
        WAREHOUSE_DIR / "dim_vehicule.parquet",
        index=False
    )

    # Dimension Chauffeur
    chauffeur = load_parquet("chauffeur")

    dim_chauffeur = chauffeur[
        ["id", "statut"]
    ].copy()

    dim_chauffeur.to_parquet(
        WAREHOUSE_DIR / "dim_chauffeur.parquet",
        index=False
    )

    print("dim_cooperative :", len(dim_cooperative), "lignes")
    print("dim_vehicule :", len(dim_vehicule), "lignes")
    print("dim_chauffeur :", len(dim_chauffeur), "lignes")

    print("\nDimensions créées avec succès !")


def build_dim_date():

    print("\n========== BUILD DIM DATE ==========")

    fact = pd.read_parquet(
        WAREHOUSE_DIR / "fact_livraison.parquet"
    )

    # Récupération des dates disponibles
    dates = pd.concat([
        fact["date_livraison"],
        fact["date_depart"],
        fact["date_fin"]
    ], ignore_index=True)

    dates = pd.to_datetime(
        dates,
        errors="coerce"
    ).dropna().dt.normalize().drop_duplicates()

    dim_date = pd.DataFrame({
        "date": dates
    })

    dim_date["date_id"] = (
        dim_date["date"].dt.strftime("%Y%m%d").astype("int64")
    )

    dim_date["jour"] = dim_date["date"].dt.day
    dim_date["mois"] = dim_date["date"].dt.month
    dim_date["annee"] = dim_date["date"].dt.year
    dim_date["trimestre"] = dim_date["date"].dt.quarter

    dim_date["jour_semaine"] = (
        dim_date["date"].dt.day_name()
    )

    dim_date = dim_date.sort_values("date")

    dim_date.to_parquet(
        WAREHOUSE_DIR / "dim_date.parquet",
        index=False
    )

    print("Nombre de dates :", len(dim_date))
    print("Dimension créée avec succès !")
    print(dim_date.head())


def validate_warehouse():

    print("\n========== WAREHOUSE VALIDATION ==========")

    fact = pd.read_parquet(
        WAREHOUSE_DIR / "fact_livraison.parquet"
    )

    dimensions = {
        "cooperative": pd.read_parquet(
            WAREHOUSE_DIR / "dim_cooperative.parquet"
        ),
        "vehicule": pd.read_parquet(
            WAREHOUSE_DIR / "dim_vehicule.parquet"
        ),
        "chauffeur": pd.read_parquet(
            WAREHOUSE_DIR / "dim_chauffeur.parquet"
        )
    }

    errors = 0

    # Vérifier l'unicité des livraisons
    duplicate_ids = fact["id"].duplicated().sum()

    print("\nLivraisons dupliquées :", duplicate_ids)
    errors += int(duplicate_ids)

    # Vérifier les clés primaires des dimensions
    for name, df in dimensions.items():

        duplicates = df["id"].duplicated().sum()

        print(f"{name} - IDs dupliqués :", duplicates)
        errors += int(duplicates)

    # Vérifier les relations entre faits et dimensions
    relationships = {
        "cooperative_id": "cooperative",
        "vehicule_id": "vehicule",
        "chauffeur_id": "chauffeur"
    }

    for fact_column, dimension_name in relationships.items():

        valid_ids = dimensions[dimension_name]["id"]

        invalid = (
            fact[fact_column].notna()
            & ~fact[fact_column].isin(valid_ids)
        ).sum()

        print(
            f"{fact_column} - références invalides : {invalid}"
        )

        errors += int(invalid)

    print("\nTotal des anomalies :", errors)

    if errors == 0:
        print("WAREHOUSE VALIDATION SUCCESSFUL")
    else:
        print("WAREHOUSE VALIDATION FAILED")



if __name__ == "__main__":
    build_fact_livraison()
    build_dimensions()
    build_dim_date()
    validate_warehouse()
