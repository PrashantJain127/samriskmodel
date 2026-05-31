package com.samrisk.service;

import java.util.List;
import org.springframework.stereotype.Component;
import com.samrisk.api.RiskScoreRequest;
import com.samrisk.config.SamRiskProperties;

@Component
public class RiskValidator {

    public void validate(RiskScoreRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Scoring request body is required and cannot be null.");
        }

        // Validate annualIncome
        if (request.annualIncome() == null) {
            throw new IllegalArgumentException("Required feature 'annualIncome' is missing/null.");
        }
        if (request.annualIncome() < 0) {
            throw new IllegalArgumentException("Annual income cannot be negative. Provided: " + request.annualIncome());
        }

        // Validate debtToIncome
        if (request.debtToIncome() == null) {
            throw new IllegalArgumentException("Required feature 'debtToIncome' is missing/null.");
        }
        if (request.debtToIncome() < 0) {
            throw new IllegalArgumentException("Debt-to-income ratio cannot be negative. Provided: " + request.debtToIncome());
        }

        // Validate creditMonths
        if (request.creditMonths() == null) {
            throw new IllegalArgumentException("Required feature 'creditMonths' is missing/null.");
        }
        if (request.creditMonths() < 0) {
            throw new IllegalArgumentException("Credit history duration (creditMonths) cannot be negative. Provided: " + request.creditMonths());
        }

        // Validate numDelinquencies24m
        if (request.numDelinquencies24m() == null) {
            throw new IllegalArgumentException("Required feature 'numDelinquencies24m' is missing/null.");
        }
        if (request.numDelinquencies24m() < 0) {
            throw new IllegalArgumentException("Number of delinquencies cannot be negative. Provided: " + request.numDelinquencies24m());
        }

        // Validate employmentYears
        if (request.employmentYears() == null) {
            throw new IllegalArgumentException("Required feature 'employmentYears' is missing/null.");
        }
        if (request.employmentYears() < 0) {
            throw new IllegalArgumentException("Employment duration (employmentYears) cannot be negative. Provided: " + request.employmentYears());
        }
    }

    public void validateMatrix(List<SamRiskProperties.ParameterRule> rules) {
        if (rules == null || rules.isEmpty()) {
            throw new IllegalArgumentException("Invalid matrix configuration: Scorecard rules list cannot be empty.");
        }

        double sum = 0.0;
        for (SamRiskProperties.ParameterRule rule : rules) {
            if (rule.getFeature() == null || rule.getFeature().isBlank()) {
                throw new IllegalArgumentException("Invalid matrix configuration: Feature identifier name is required on all parameter rules.");
            }
            if (rule.getWeight() < 0.0) {
                throw new IllegalArgumentException("Invalid matrix configuration: Weight cannot be negative for feature: " + rule.getFeature());
            }
            if (rule.getBands() == null || rule.getBands().isEmpty()) {
                throw new IllegalArgumentException("Invalid matrix configuration: Parameter bands cannot be empty for feature: " + rule.getFeature());
            }
            for (SamRiskProperties.Band band : rule.getBands()) {
                if (band.getRiskPoints() < 0.0 || band.getRiskPoints() > 100.0) {
                    throw new IllegalArgumentException("Invalid matrix configuration: Risk points must be between 0 and 100. Provided: " + band.getRiskPoints());
                }
            }
            sum += rule.getWeight();
        }

        // Validate that total weight equals exactly 1.0 (or 100% in integer weights)
        // Allow a small epsilon for double precision rounding errors
        if (Math.abs(sum - 1.0) > 1e-4 && Math.abs(sum - 100.0) > 1e-4) {
            throw new IllegalArgumentException("Invalid matrix configuration: Total weight sum must equal exactly 100% (or 1.0). Current sum: " + (sum * 100) + "%");
        }
    }
}
