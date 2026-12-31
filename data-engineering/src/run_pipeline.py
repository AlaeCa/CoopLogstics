
from pathlib import Path
import subprocess
import sys
from datetime import datetime

PROJECT_ROOT = Path(__file__).resolve().parents[2]
SRC_DIR = PROJECT_ROOT / "data-engineering" / "src"
REPORTS_DIR = PROJECT_ROOT / "data-engineering" / "reports"

REPORTS_DIR.mkdir(parents=True, exist_ok=True)

LOG_FILE = REPORTS_DIR / "pipeline_log.txt"

STEPS = [
    ("ETL", "etl.py"),
    ("DATA QUALITY", "quality.py"),
    ("DATA WAREHOUSE", "warehouse.py"),
    ("SQL ANALYTICS", "analytics.py"),
]


def run_step(name, script):
    script_path = SRC_DIR / script

    print(f"\n{'=' * 50}")
    print(f"EXECUTION : {name}")
    print(f"{'=' * 50}")

    result = subprocess.run(
        [sys.executable, str(script_path)],
        cwd=PROJECT_ROOT,
        capture_output=True,
        text=True
    )

    print(result.stdout)

    if result.stderr:
        print("ERREURS / AVERTISSEMENTS :")
        print(result.stderr)

    if result.returncode != 0:
        raise RuntimeError(
            f"L'étape {name} a échoué. Code : {result.returncode}"
        )


def main():
    start_time = datetime.now()

    print("\n========== DATA ENGINEERING PIPELINE ==========")
    print("Début :", start_time.strftime("%Y-%m-%d %H:%M:%S"))

    try:
        for name, script in STEPS:
            run_step(name, script)

        status = "SUCCESS"
        print("\nPIPELINE TERMINE AVEC SUCCES")

    except Exception as error:
        status = "FAILED"
        print("\nPIPELINE ECHOUE :", error)

    end_time = datetime.now()
    duration = (end_time - start_time).total_seconds()

    log_content = f"""
========== PIPELINE LOG ==========
Date début : {start_time}
Date fin   : {end_time}
Durée      : {duration:.2f} secondes
Statut     : {status}
==================================
"""

    with open(LOG_FILE, "a", encoding="utf-8") as file:
        file.write(log_content)

    print(f"\nLog enregistré : {LOG_FILE}")
    print(f"Durée totale : {duration:.2f} secondes")

    if status == "FAILED":
        sys.exit(1)


if __name__ == "__main__":
    main()
