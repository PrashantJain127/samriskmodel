package com.samrisk.api;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RiskFormulaConfigResponse(
        ScoringMode scoringMode,
        double hybridMlWeight,
        double hybridFormulaWeight,
        List<Map<String, Object>> parameters
) {
}
