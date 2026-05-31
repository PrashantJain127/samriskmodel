"""Paths and column names for the risk scoring pipeline."""

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DATA_DIR = ROOT / "data"
MODEL_DIR = ROOT / "models"

FEATURE_COLUMNS = [
    "annual_income",
    "debt_to_income",
    "credit_months",
    "num_delinquencies_24m",
    "employment_years",
]
TARGET_COLUMN = "high_risk"
MODEL_PATH = MODEL_DIR / "risk_pipeline.joblib"
