"""
HTTP API for SamLMS integration: POST JSON features -> risk scores.

Run from repo `risk-scoring-sklearn` directory (after train + pip install):
  python -m src.api_server

Env:
  RISK_SCORING_PORT (default 8765)
  RISK_SCORING_MODEL (optional path to joblib; default from config.MODEL_PATH)
"""

from __future__ import annotations

import os
from pathlib import Path

import joblib
import pandas as pd
from flask import Flask, jsonify, request

from .config import FEATURE_COLUMNS, MODEL_PATH

app = Flask(__name__)
_pipeline = None


def _model_path() -> Path:
    override = os.environ.get("RISK_SCORING_MODEL")
    return Path(override) if override else MODEL_PATH


def _load_pipeline():
    global _pipeline
    path = _model_path()
    if not path.is_file():
        print(f"Model file not found at {path}. Starting automatic training pipeline...")
        try:
            import sys
            from .train import main as train_model
            # Clear command line arguments during auto-train to prevent Flask/Gunicorn args from breaking argparse
            old_argv = sys.argv
            sys.argv = [sys.argv[0]]
            train_model()
            sys.argv = old_argv
            print("Automatic training completed successfully!")
        except Exception as e:
            print(f"FAILED to auto-train model pipeline: {e}")
            raise FileNotFoundError(
                f"Model not found at {path} and auto-training failed: {e}"
            ) from e
    _pipeline = joblib.load(path)


@app.get("/health")
def health():
    path = _model_path()
    ok = path.is_file() and _pipeline is not None
    return jsonify({
        "status": "UP" if ok else "DOWN",
        "modelPath": str(path),
        "application": "UP",
        "pythonModel": "UP" if ok else "DOWN",
        "version": "1.0.0"
    }), 200 if ok else 503



@app.post("/v1/score")
def score():
    if _pipeline is None:
        return jsonify({"error": "model not loaded"}), 503

    body = request.get_json(silent=True)
    if not body:
        return jsonify({"error": "expected JSON body"}), 400

    # Accept camelCase (Java) or snake_case
    def g(*keys):
        for k in keys:
            if k in body and body[k] is not None:
                return body[k]
        return None

    row = {
        "annual_income": g("annualIncome", "annual_income"),
        "debt_to_income": g("debtToIncome", "debt_to_income"),
        "credit_months": g("creditMonths", "credit_months"),
        "num_delinquencies_24m": g("numDelinquencies24m", "num_delinquencies_24m"),
        "employment_years": g("employmentYears", "employment_years"),
    }
    if any(v is None for v in row.values()):
        return jsonify(
            {
                "error": "missing fields",
                "required": [
                    "annualIncome",
                    "debtToIncome",
                    "creditMonths",
                    "numDelinquencies24m",
                    "employmentYears",
                ],
            }
        ), 400

    try:
        X = pd.DataFrame([row], columns=FEATURE_COLUMNS).astype(float)
    except (TypeError, ValueError) as e:
        return jsonify({"error": "invalid numeric input", "detail": str(e)}), 400

    p = float(_pipeline.predict_proba(X)[0, 1])
    score100 = round(p * 100.0, 2)
    return jsonify(
        {
            "riskProbability": p,
            "riskScore0To100": score100,
            "features": row,
        }
    )


def create_app():
    _load_pipeline()
    return app


if __name__ == "__main__":
    _load_pipeline()
    port = int(os.environ.get("RISK_SCORING_PORT", "8765"))
    app.run(host="0.0.0.0", port=port, debug=False)
