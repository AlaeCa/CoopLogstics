
import pandas as pd
from pathlib import Path
from quality import analyze_quality

# ==========================================
# CONFIGURATION
# ==========================================

PROJECT_ROOT = Path(__file__).resolve().parents[2]

DATA_DIR = PROJECT_ROOT / "demo_data"
OUTPUT_DIR = PROJECT_ROOT / "data-engineering" / "output"
REPORT_DIR = PROJECT_ROOT / "data-engineering" / "reports"


# ==========================================
# 1. EXTRACT
# ==========================================

def extract_data():

    print("\n========== EXTRACT ==========")

    if not DATA_DIR.exists():
        raise FileNotFoundError(
            f"Dossier introuvable : {DATA_DIR}"
        )

    csv_files = sorted(DATA_DIR.glob("*.csv"))

    if not csv_files:
        raise FileNotFoundError(
            "Aucun fichier CSV trouvé."
        )

    data = {}

    for file in csv_files:
        df = pd.read_csv(file)

        data[file.stem] = df

        print(
            f"{file.name}: {len(df)} lignes"
        )

    print(
        f"\nTotal : {len(data)} tables extraites."
    )

    return data


# ==========================================
# 2. TRANSFORM
# ==========================================

def transform_data(data):

    print("\n========== TRANSFORM ==========")

    transformed = {}

    for table_name, df in data.items():

        df = df.copy()

        # Nettoyage des espaces dans les colonnes texte
        text_columns = df.select_dtypes(
            include=["object", "string"]
        ).columns

        for column in text_columns:
            df[column] = df[column].str.strip()

        transformed[table_name] = df

        print(
            f"{table_name}: transformation terminée"
        )

    return transformed


# ==========================================
# 3. LOAD
# ==========================================

def load_data(data):

    print("\n========== LOAD ==========")

    OUTPUT_DIR.mkdir(
        parents=True,
        exist_ok=True
    )

    for table_name, df in data.items():

        output_file = OUTPUT_DIR / f"{table_name}.parquet"

        df.to_parquet(
            output_file,
            index=False
        )

        print(
            f"{output_file.name}: enregistré"
        )


# ==========================================
# 4. DATA QUALITY
# ==========================================

def generate_quality_report(data):

    print("\n========== DATA QUALITY ==========")

    REPORT_DIR.mkdir(
        parents=True,
        exist_ok=True
    )

    results = analyze_quality(data)

    columns = [
        "table",
        "column",
        "missing_values",
        "percentage"
    ]

    report = pd.DataFrame(
        results,
        columns=columns
    )

    report_file = REPORT_DIR / "missing_values_report.csv"

    report.to_csv(
        report_file,
        index=False
    )

    if report.empty:
        print("Aucune valeur manquante détectée.")

    else:
        print(report.to_string(index=False))

    print(
        f"\nRapport enregistré : {report_file}"
    )


# ==========================================
# MAIN PIPELINE
# ==========================================

def main():

    print("\n================================")
    print("       COOPLOGISTICS ETL")
    print("================================")

    # Extraction
    data = extract_data()

    # Analyse qualité des données sources
    generate_quality_report(data)

    # Transformation
    transformed_data = transform_data(data)

    # Chargement
    load_data(transformed_data)

    print("\n================================")
    print("       ETL TERMINE AVEC SUCCES")
    print("================================")


if __name__ == "__main__":
    main()
