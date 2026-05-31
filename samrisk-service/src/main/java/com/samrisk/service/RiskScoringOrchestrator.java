package com.samrisk.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.samrisk.api.RiskFormulaConfigResponse;
import com.samrisk.api.RiskScoreRequest;
import com.samrisk.api.RiskScoreResponse;
import com.samrisk.api.ScoringMode;
import com.samrisk.service.formula.ConfigurableRiskFormulaEngine;
import com.samrisk.config.SamRiskProperties;

@Service
public class RiskScoringOrchestrator {

    private final SamRiskProperties properties;
    private final ConfigurableRiskFormulaEngine formulaEngine;
    private final MlRiskScoringBridge mlBridge;

    public RiskScoringOrchestrator(
            SamRiskProperties properties,
            ConfigurableRiskFormulaEngine formulaEngine,
            MlRiskScoringBridge mlBridge) {
        this.properties = properties;
        this.formulaEngine = formulaEngine;
        this.mlBridge = mlBridge;
    }

    public boolean isScoringAvailable() {
        ScoringMode mode = properties.getScoring().getMode();
        return switch (mode) {
            case FORMULA -> formulaEngine.isEnabled();
            case ML -> mlBridge.isEnabled();
            case HYBRID -> formulaEngine.isEnabled() || mlBridge.isEnabled();
        };
    }

    public ScoringMode getMode() {
        return properties.getScoring().getMode();
    }

    public RiskScoreResponse score(RiskScoreRequest request) {
        ScoringMode mode = properties.getScoring().getMode();
        return switch (mode) {
            case FORMULA -> formulaEngine.score(request);
            case ML -> scoreMlOnly(request);
            case HYBRID -> scoreHybrid(request);
        };
    }

    public RiskFormulaConfigResponse getFormulaConfig() {
        List<Map<String, Object>> params = properties.getFormula().getParameters().stream()
                .map(rule -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("feature", rule.getFeature());
                    m.put("weight", rule.getWeight());
                    m.put("bands", rule.getBands().stream()
                            .map(b -> Map.of(
                                    "maxValue", b.getMaxValue(),
                                    "riskPoints", b.getRiskPoints()))
                            .collect(Collectors.toList()));
                    return m;
                })
                .collect(Collectors.toList());

        return new RiskFormulaConfigResponse(
                properties.getScoring().getMode(),
                properties.getScoring().getHybrid().getMlWeight(),
                properties.getScoring().getHybrid().getFormulaWeight(),
                params);
    }

    private RiskScoreResponse scoreMlOnly(RiskScoreRequest request) {
        RiskScoreResponse ml = mlBridge.score(request);
        return new RiskScoreResponse(
                ml.riskProbability(),
                ml.riskScore0To100(),
                ml.features() != null ? ml.features() : featureMap(request),
                "ML",
                null,
                ml.riskScore0To100(),
                null);
    }

    private RiskScoreResponse scoreHybrid(RiskScoreRequest request) {
        Double formulaScore = null;
        Double mlScore = null;
        Map<String, Object> breakdown = new LinkedHashMap<>();

        if (formulaEngine.isEnabled()) {
            RiskScoreResponse formula = formulaEngine.score(request);
            formulaScore = formula.formulaRiskScore0To100();
            breakdown.put("formula", formula.formulaBreakdown());
        }
        if (mlBridge.isEnabled()) {
            RiskScoreResponse ml = mlBridge.score(request);
            mlScore = ml.riskScore0To100();
            breakdown.put("mlRiskScore0To100", mlScore);
        }

        if (formulaScore == null && mlScore == null) {
            throw new IllegalStateException(
                    "HYBRID mode requires samrisk.formula.enabled or samrisk.scoring.ml-enabled");
        }
        if (formulaScore == null) {
            return scoreMlOnly(request);
        }
        if (mlScore == null) {
            return formulaEngine.score(request);
        }

        double wMl = properties.getScoring().getHybrid().getMlWeight();
        double wFormula = properties.getScoring().getHybrid().getFormulaWeight();
        double wSum = wMl + wFormula;
        if (wSum <= 0) {
            wMl = 0.5;
            wFormula = 0.5;
            wSum = 1.0;
        }

        double combined =
                (mlScore * wMl / wSum) + (formulaScore * wFormula / wSum);
        double riskScore = round(combined, 2);
        double probability = round(riskScore / 100.0, 6);

        breakdown.put("hybridMlWeight", wMl);
        breakdown.put("hybridFormulaWeight", wFormula);
        breakdown.put("combinedRiskScore0To100", riskScore);

        return new RiskScoreResponse(
                probability,
                riskScore,
                featureMap(request),
                "HYBRID",
                breakdown,
                mlScore,
                formulaScore);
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
