package com.samrisk.api;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CustomerRiskScoreResponse(
        String customerId,
        RiskScoreRequest features,
        RiskScoreResponse score
) {
}
