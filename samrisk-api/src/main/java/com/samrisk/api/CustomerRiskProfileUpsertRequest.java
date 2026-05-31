package com.samrisk.api;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CustomerRiskProfileUpsertRequest(
        String customerId,
        Double annualIncome,
        Double employmentYears,
        Double debtToIncome,
        String incomeSource
) {
}
