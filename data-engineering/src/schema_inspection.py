
import pandas as pd
from pathlib import Path

PROJECT_ROOT = Path(__file__).resolve().parents[2]
DATA_DIR = PROJECT_ROOT / "demo_data"


def inspect_schema():

    print("\n========== SCHEMA INSPECTION ==========")

    for file in sorted(DATA_DIR.glob("*.csv")):

        df = pd.read_csv(file)

        print(f"\nTABLE : {file.stem}")
        print("-" * 50)

        for column in df.columns:

            print(
                f"{column:<35} {df[column].dtype}"
            )


if __name__ == "__main__":
    inspect_schema()
