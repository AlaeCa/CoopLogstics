
import pandas as pd
from pathlib import Path

PROJECT_ROOT = Path(__file__).resolve().parents[2]
DATA_DIR = PROJECT_ROOT / "demo_data"
REPORT_DIR = PROJECT_ROOT / "data-engineering" / "reports"


# Relations candidates : table enfant, colonne, table parent
FOREIGN_KEYS = [
    ("commande", "cooperative_id", "cooperative"),
    ("commande", "adresse_origine_id", "adresse"),
    ("commande", "adresse_destination_id", "adresse"),
    ("colis", "commande_id", "commande"),
    ("facture", "cooperative_id", "cooperative"),
    ("livraison", "commande_id", "commande"),
    ("livraison", "tournee_id", "tournee"),
    ("incident", "livraison_id", "livraison"),
    ("maintenance", "vehicule_id", "vehicule"),
    ("position_gps", "tournee_id", "tournee"),
    ("preuve_livraison", "livraison_id", "livraison"),
    ("reclamation", "commande_id", "commande"),
    ("repartition_cout", "tournee_id", "tournee"),
    ("repartition_cout", "cooperative_id", "cooperative"),
    ("simulation", "tournee_id", "tournee"),
    ("tournee", "vehicule_id", "vehicule"),
    ("tournee", "chauffeur_id", "chauffeur"),
    ("tournee_commande", "tournee_id", "tournee"),
    ("tournee_commande", "commande_id", "commande"),
    ("arret", "tournee_id", "tournee"),
    ("affectation_vehicule", "vehicule_id", "vehicule"),
    ("affectation_vehicule", "chauffeur_id", "chauffeur"),
    ("disponibilite", "chauffeur_id", "chauffeur"),
    ("utilisateur", "cooperative_id", "cooperative"),
    ("validation_mutualisation", "tournee_id", "tournee"),
    ("validation_mutualisation", "cooperative_id", "cooperative"),
]


DATE_COLUMNS = [
    "created_at", "updated_at",
    "date_creation", "livraison_souhaitee",
    "date_debut", "date_fin",
    "date_emission", "date_signalement",
    "date_livraison", "date_validation",
    "date_simulation", "date_depart",
    "horodatage"
]


def load_tables():
    tables = {}

    for file in DATA_DIR.glob("*.csv"):
        tables[file.stem] = pd.read_csv(file)

    return tables


def add_result(results, table, check, errors, details):
    results.append({
        "table": table,
        "check": check,
        "errors": errors,
        "details": details
    })


def check_primary_keys(tables, results):
    for name, df in tables.items():

        if "id" not in df.columns:
            continue

        duplicates = int(df["id"].duplicated().sum())
        missing = int(df["id"].isna().sum())

        add_result(
            results, name, "Primary key - duplicates",
            duplicates, "Identifiants dupliqués"
        )

        add_result(
            results, name, "Primary key - missing",
            missing, "Identifiants manquants"
        )


def check_foreign_keys(tables, results):
    for child, column, parent in FOREIGN_KEYS:

        if child not in tables or parent not in tables:
            continue

        child_df = tables[child]
        parent_df = tables[parent]

        if column not in child_df.columns or "id" not in parent_df.columns:
            continue

        values = child_df[column].dropna()
        parent_ids = set(parent_df["id"].dropna())

        invalid = int((~values.isin(parent_ids)).sum())

        add_result(
            results,
            child,
            f"Foreign key - {column} -> {parent}",
            invalid,
            "Références absentes dans la table parent"
        )


def check_dates(tables, results):
    for name, df in tables.items():

        for column in DATE_COLUMNS:

            if column not in df.columns:
                continue

            values = df[column]
            non_empty = values.notna() & values.astype(str).str.strip().ne("")

            parsed = pd.to_datetime(
                values[non_empty],
                errors="coerce",
                format="mixed"
            )

            invalid = int(parsed.isna().sum())

            add_result(
                results,
                name,
                f"Date format - {column}",
                invalid,
                "Dates non reconnues"
            )


def check_numeric_values(tables, results):
    for name, df in tables.items():

        for column in df.columns:

            if column in ["latitude"]:
                invalid = int((~df[column].between(-90, 90)).sum())

            elif column == "longitude":
                invalid = int((~df[column].between(-180, 180)).sum())

            elif (
                column.startswith("capacite_")
                or column in [
                    "poids", "volume", "poids_total",
                    "volume_total", "poids_charge",
                    "volume_charge", "montant",
                    "montant_total", "cout_total",
                    "cout_isole", "cout_mutualise",
                    "economie_estimee", "distance_totale",
                    "consommation"
                ]
            ):
                invalid = int((df[column] < 0).sum())

            elif column == "pourcentage":
                invalid = int(
                    (~df[column].between(0, 100)).sum()
                )

            else:
                continue

            add_result(
                results,
                name,
                f"Numeric range - {column}",
                invalid,
                "Valeurs hors limites attendues"
            )


def main():
    print("\n========== DATA QUALITY CHECK ==========")

    tables = load_tables()
    results = []

    check_primary_keys(tables, results)
    check_foreign_keys(tables, results)
    check_dates(tables, results)
    check_numeric_values(tables, results)

    REPORT_DIR.mkdir(parents=True, exist_ok=True)

    report = pd.DataFrame(results)

    output = REPORT_DIR / "data_quality_report.csv"
    report.to_csv(output, index=False)

    print(f"\nTables analysées : {len(tables)}")
    print(f"Contrôles effectués : {len(report)}")
    print(f"Anomalies détectées : {report['errors'].sum()}")
    print(f"\nRapport enregistré : {output}")

    print("\nDétail des contrôles avec anomalies :")
    print(report[report["errors"] > 0].to_string(index=False))


if __name__ == "__main__":
    main()
