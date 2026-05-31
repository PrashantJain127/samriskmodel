package com.samrisk.api;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record BureauSnapshotUpsertRequest(
        String customerId,
        String bureauSource,
        Integer creditMonths,
        Integer numDelinquencies24m,
        Double totalMonthlyObligations,
        LocalDateTime pulledAt,
        String rawReference
) {
}
