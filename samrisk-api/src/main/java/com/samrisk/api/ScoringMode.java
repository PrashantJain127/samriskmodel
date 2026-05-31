package com.samrisk.api;

public enum ScoringMode {
    /** Matrix / scorecard formula from {@code samrisk.formula.*} config only. */
    FORMULA,
    /** scikit-learn HTTP sidecar only. */
    ML,
    /** Weighted blend of formula and ML scores. */
    HYBRID
}
