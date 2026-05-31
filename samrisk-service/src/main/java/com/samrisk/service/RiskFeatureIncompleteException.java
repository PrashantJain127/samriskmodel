package com.samrisk.service;

import java.util.List;

public class RiskFeatureIncompleteException extends IllegalStateException {

    private final List<String> missingFields;

    public RiskFeatureIncompleteException(String customerId, List<String> missingFields) {
        super("Risk features incomplete for customer " + customerId + ": missing " + missingFields);
        this.missingFields = List.copyOf(missingFields);
    }

    public List<String> getMissingFields() {
        return missingFields;
    }
}
