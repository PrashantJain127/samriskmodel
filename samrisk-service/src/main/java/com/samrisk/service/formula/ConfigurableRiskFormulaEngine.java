package com.samrisk.service.formula;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.samrisk.api.RiskScoreRequest;
import com.samrisk.api.RiskScoreResponse;
import com.samrisk.config.SamRiskProperties;

/**
 * Matrix-driven inclusive finance scorecard: weighted sum of band lookups per feature.
 * Higher {@code riskScore0To100} = higher risk.
 */
@Service
public class ConfigurableRiskFormulaEngine {

    private final SamRiskProperties properties;

    public ConfigurableRiskFormulaEngine(SamRiskProperties properties) {
        this.properties = properties;
    }

    public boolean isEnabled() {
        return properties.getFormula().isEnabled();
    }

    public RiskScoreResponse score(RiskScoreRequest request) {
        if (!isEnabled()) {
            throw new IllegalStateException("samrisk.formula.enabled is false");
        }
        List<SamRiskProperties.ParameterRule> rules = properties.getFormula().getParameters();
        if (rules == null || rules.isEmpty()) {
            throw new IllegalStateException("samrisk.formula.parameters is empty");
        }

        double weightSum = rules.stream().mapToDouble(SamRiskProperties.ParameterRule::getWeight).sum();
        if (weightSum <= 0) {
            throw new IllegalStateException("Formula parameter weights must sum to > 0");
        }

        Map<String, Object> breakdown = new LinkedHashMap<>();
        double weightedRisk = 0;

        for (SamRiskProperties.ParameterRule rule : rules) {
            double rawValue = resolveFeatureValue(request, rule.getFeature());
            double bandPoints = lookupBandPoints(rawValue, rule.getBands());
            double normalizedWeight = rule.getWeight() / weightSum;
            double contribution = bandPoints * normalizedWeight;
            weightedRisk += contribution;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("rawValue", rawValue);
            row.put("bandRiskPoints", bandPoints);
            row.put("weight", rule.getWeight());
            row.put("normalizedWeight", round(normalizedWeight, 4));
            row.put("weightedContribution", round(contribution, 2));
            breakdown.put(rule.getFeature(), row);
        }

        double riskScore = round(weightedRisk, 2);
        double probability = round(riskScore / 100.0, 6);

        Map<String, Object> features = featureMap(request);
        breakdown.put("_formulaTotalRiskScore", riskScore);

        return new RiskScoreResponse(
                probability,
                riskScore,
                features,
                "FORMULA",
                breakdown,
                null,
                riskScore);
    }

    private static double lookupBandPoints(double value, List<SamRiskProperties.Band> bands) {
        if (bands == null || bands.isEmpty()) {
            throw new IllegalStateException("Parameter bands cannot be empty");
        }
        for (SamRiskProperties.Band band : bands) {
            if (value <= band.getMaxValue()) {
                return band.getRiskPoints();
            }
        }
        return bands.get(bands.size() - 1).getRiskPoints();
    }

    private static double resolveFeatureValue(RiskScoreRequest request, String feature) {
        return switch (feature) {
            case "annualIncome" -> require(request.annualIncome(), feature);
            case "debtToIncome" -> require(request.debtToIncome(), feature);
            case "creditMonths" -> require(request.creditMonths(), feature);
            case "numDelinquencies24m" -> require(request.numDelinquencies24m(), feature);
            case "employmentYears" -> require(request.employmentYears(), feature);
            default -> throw new IllegalArgumentException("Unknown formula feature: " + feature);
        };
    }

    private static double require(Number value, String feature) {
        if (value == null) {
            throw new IllegalArgumentException("Missing feature for formula: " + feature);
        }
        return value.doubleValue();
    }

    private static Map<String, Object> featureMap(RiskScoreRequest request) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("annualIncome", request.annualIncome());
        m.put("debtToIncome", request.debtToIncome());
        m.put("creditMonths", request.creditMonths());
        m.put("numDelinquencies24m", request.numDelinquencies24m());
        m.put("employmentYears", request.employmentYears());
        return m;
    }

    private static double round(double v, int scale) {
        return BigDecimal.valueOf(v).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }
}
