"""
Train risk model from CSV.

Usage (from repo root or risk-scoring-sklearn):
  python -m src.train --csv data/sample_customers.csv

If your specification document defines different columns or labels,
edit FEATURE_COLUMNS / TARGET_COLUMN in config.py and align the CSV.
"""

from __future__ import annotations

import argparse
from pathlib import Path

import joblib
import pandas as pd
from sklearn.metrics import classification_report, roc_auc_score
from sklearn.model_selection import train_test_split

from .config import FEATURE_COLUMNS, MODEL_DIR, MODEL_PATH, TARGET_COLUMN
from .pipeline_model import build_risk_pipeline


def main() -> None:
    parser = argparse.ArgumentParser(description="Train risk scoring pipeline.")
    parser.add_argument(
        "--csv",
        type=Path,
        default=Path(__file__).resolve().parents[1] / "data" / "sample_customers.csv",
        help="Training CSV path",
    )
    parser.add_argument("--test-size", type=float, default=0.25)
    parser.add_argument("--random-state", type=int, default=42)
    args = parser.parse_args()

    df = pd.read_csv(args.csv)
    missing = set(FEATURE_COLUMNS + [TARGET_COLUMN]) - set(df.columns)
    if missing:
        raise SystemExit(f"CSV missing columns: {sorted(missing)}")

    X = df[FEATURE_COLUMNS]
    y = df[TARGET_COLUMN].astype(int)

    X_train, X_test, y_train, y_test = train_test_split(
        X,
        y,
        test_size=args.test_size,
        random_state=args.random_state,
        stratify=y,
    )

    pipe = build_risk_pipeline(random_state=args.random_state)
    pipe.fit(X_train, y_train)

    proba = pipe.predict_proba(X_test)[:, 1]
    pred = (proba >= 0.5).astype(int)
    print("ROC-AUC:", round(float(roc_auc_score(y_test, proba)), 4))
    print(classification_report(y_test, pred, digits=3))

    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    joblib.dump(pipe, MODEL_PATH)
    print(f"Saved pipeline to {MODEL_PATH}")


if __name__ == "__main__":
    main()
