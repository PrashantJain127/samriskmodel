package com.samrisk.api;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RiskScoreRequest(
        Double annualIncome,
        Double debtToIncome,
        Integer creditMonths,
        Integer numDelinquencies24m,
        Double employmentYears
) {
}
