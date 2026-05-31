"""Build sklearn preprocessing + classifier for risk (high_risk probability)."""

from sklearn.compose import ColumnTransformer
from sklearn.ensemble import GradientBoostingClassifier
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler

from .config import FEATURE_COLUMNS


def build_risk_pipeline(random_state: int = 42) -> Pipeline:
    """
    Returns a pipeline that outputs high-risk probability via predict_proba[:, 1].

    GradientBoosting handles non-linearities common in risk features without
    explicit hand-tuned scorecards. Swap for LogisticRegression if you need
    linear, interpretable coefficients.
    """
    preprocessor = ColumnTransformer(
        transformers=[
            ("num", StandardScaler(), FEATURE_COLUMNS),
        ],
        remainder="drop",
    )
    clf = GradientBoostingClassifier(
        random_state=random_state,
        max_depth=3,
        learning_rate=0.1,
        n_estimators=100,
    )
    return Pipeline(
        steps=[
            ("prep", preprocessor),
            ("clf", clf),
        ]
    )
