package com.samrisk.api;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RiskScoreResponse(
        Double riskProbability,
        Double riskScore0To100,
        Map<String, Object> features,
        /** FORMULA, ML, or HYBRID */
        String scoringMode,
        /** Per-parameter weighted risk points from the scorecard matrix */
        Map<String, Object> formulaBreakdown,
        /** Present when mode is HYBRID or ML */
        Double mlRiskScore0To100,
        /** Present when mode is HYBRID or FORMULA */
        Double formulaRiskScore0To100
) {
    public RiskScoreResponse(Double riskProbability, Double riskScore0To100, Map<String, Object> features) {
        this(riskProbability, riskScore0To100, features, null, null, null, null);
    }
}
