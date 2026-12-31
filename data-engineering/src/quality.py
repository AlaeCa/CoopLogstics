
def analyze_quality(data):
    results = []

    for table_name, df in data.items():
        for column in df.columns:
            missing = int(df[column].isna().sum())

            if missing > 0:
                results.append({
                    "table": table_name,
                    "column": column,
                    "missing_values": missing,
                    "percentage": round(
                        missing / len(df) * 100, 2
                    )
                })

    return results
