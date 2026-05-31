"""
Score new customers: risk probability and 0–100 risk score.

Usage:
  python -m src.score --model models/risk_pipeline.joblib --csv data/sample_customers.csv

Or pipe a single row via CLI flags (see --help).
"""

from __future__ import annotations

import argparse
from pathlib import Path

import joblib
import pandas as pd

from .config import FEATURE_COLUMNS, MODEL_PATH


def probability_to_score(p_high_risk: float) -> float:
    """Map P(high_risk) to a 0–100 scale (higher = riskier)."""
    return round(float(p_high_risk) * 100.0, 2)


def main() -> None:
    parser = argparse.ArgumentParser(description="Score rows with trained pipeline.")
    parser.add_argument("--model", type=Path, default=MODEL_PATH)
    parser.add_argument("--csv", type=Path, help="CSV with same feature columns as training")
    args = parser.parse_args()

    if not args.model.is_file():
        raise SystemExit(f"Model not found: {args.model}. Run: python -m src.train")

    pipe = joblib.load(args.model)

    if args.csv:
        df = pd.read_csv(args.csv)
        missing = set(FEATURE_COLUMNS) - set(df.columns)
        if missing:
            raise SystemExit(f"CSV missing columns: {sorted(missing)}")
        X = df[FEATURE_COLUMNS]
    else:
        raise SystemExit("Provide --csv with feature columns for batch scoring.")

    p = pipe.predict_proba(X)[:, 1]
    out = df.copy()
    out["risk_probability"] = p
    out["risk_score_0_100"] = [probability_to_score(x) for x in p]
    pd.set_option("display.max_columns", None)
    pd.set_option("display.width", 200)
    print(out.to_string(index=False))


if __name__ == "__main__":
    main()
