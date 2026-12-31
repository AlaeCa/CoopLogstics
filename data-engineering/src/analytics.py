
from pathlib import Path
import duckdb

# Chemins du projet
PROJECT_ROOT = Path(__file__).resolve().parents[2]
WAREHOUSE_DIR = PROJECT_ROOT / "data-engineering" / "warehouse"
REPORTS_DIR = PROJECT_ROOT / "data-engineering" / "reports"

REPORTS_DIR.mkdir(parents=True, exist_ok=True)

# Connexion DuckDB
con = duckdb.connect()


def run_analytics():
    fact_path = (WAREHOUSE_DIR / "fact_livraison.parquet").as_posix()

    print("\n========== SQL ANALYTICS ==========\n")

    # 1. Nombre de livraisons par statut
    print("1. LIVRAISONS PAR STATUT")
    result = con.execute(f"""
        SELECT statut, COUNT(*) AS nombre_livraisons
        FROM read_parquet('{fact_path}')
        GROUP BY statut
        ORDER BY nombre_livraisons DESC
    """).df()
    print(result)

    # 2. Nombre de livraisons par cooperative
    print("\n2. LIVRAISONS PAR COOPERATIVE")
    result = con.execute(f"""
        SELECT
            c.code AS cooperative,
            COUNT(f.id) AS nombre_livraisons
        FROM read_parquet('{fact_path}') f
        LEFT JOIN read_parquet(
            '{(WAREHOUSE_DIR / "dim_cooperative.parquet").as_posix()}'
        ) c
        ON f.cooperative_id = c.id
        GROUP BY c.code
        ORDER BY nombre_livraisons DESC
    """).df()
    print(result)

    # 3. Distance totale parcourue
    print("\n3. DISTANCE TOTALE")
    result = con.execute(f"""
        SELECT
            ROUND(SUM(distance_totale), 2) AS distance_totale
        FROM read_parquet('{fact_path}')
    """).df()
    print(result)

    # 4. Coût total des livraisons
    print("\n4. COUT TOTAL")
    result = con.execute(f"""
        SELECT
            ROUND(SUM(cout_total), 2) AS cout_total
        FROM read_parquet('{fact_path}')
    """).df()
    print(result)

    # 5. Poids moyen par livraison
    print("\n5. POIDS MOYEN")
    result = con.execute(f"""
        SELECT
            ROUND(AVG(poids_total), 2) AS poids_moyen
        FROM read_parquet('{fact_path}')
    """).df()
    print(result)

    # 6. Livraisons par mois
    print("\n6. LIVRAISONS PAR MOIS")
    result = con.execute(f"""
        SELECT
            EXTRACT(YEAR FROM CAST(date_livraison AS DATE)) AS annee,
            EXTRACT(MONTH FROM CAST(date_livraison AS DATE)) AS mois,
            COUNT(*) AS nombre_livraisons
        FROM read_parquet('{fact_path}')
        WHERE date_livraison IS NOT NULL
        GROUP BY annee, mois
        ORDER BY annee, mois
    """).df()
    print(result)

    # Export des analyses
    output_path = REPORTS_DIR / "analytics_livraisons.csv"

    con.execute(f"""
        COPY (
            SELECT statut, COUNT(*) AS nombre_livraisons
            FROM read_parquet('{fact_path}')
            GROUP BY statut
            ORDER BY nombre_livraisons DESC
        )
        TO '{output_path.as_posix()}'
        (HEADER, DELIMITER ',')
    """)

    print(f"\nRapport exporté : {output_path}")
    print("\n========== ANALYTICS TERMINE ==========")


if __name__ == "__main__":
    run_analytics()
