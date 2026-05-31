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
import com.samrisk.data.model.ScoringMatrix;
import com.samrisk.data.model.ScoringMatrixBand;
import com.samrisk.service.ScoringMatrixService;

/**
 * Dynamic DB scorecard calculation engine: weighted sum of dynamic band points.
 * Fully configurable by business users without modifications to source code.
 */
@Service
public class ConfigurableRiskFormulaEngine {

    private final SamRiskProperties properties;
    private final ScoringMatrixService scoringMatrixService;

    public ConfigurableRiskFormulaEngine(
            SamRiskProperties properties, 
            ScoringMatrixService scoringMatrixService) {
        this.properties = properties;
        this.scoringMatrixService = scoringMatrixService;
    }

    public boolean isEnabled() {
        return properties.getFormula().isEnabled();
    }

    public RiskScoreResponse score(RiskScoreRequest request) {
        if (!isEnabled()) {
            throw new IllegalStateException("samrisk.formula.enabled is false");
        }

        // Fetch dynamic active matrix from database
        ScoringMatrix activeMatrix = scoringMatrixService.getActiveMatrix();

        double wIncome = activeMatrix.getIncomeWeight();
        double wDti = activeMatrix.getDtiWeight();
        double wCreditMonths = activeMatrix.getCreditMonthsWeight();
        double wDelinquencies = activeMatrix.getCibilWeight(); // Maps to cibil/credit history weight
        double wEmployment = activeMatrix.getEmploymentWeight();
        double weightSum = wIncome + wDti + wCreditMonths + wDelinquencies + wEmployment;
        
        if (weightSum <= 0.0) {
            throw new IllegalStateException("Database matrix weights must sum to > 0");
        }

        Map<String, Object> breakdown = new LinkedHashMap<>();
        
        // Evaluate each of the 5 parameters
        double pIncome = lookupPoints(request.annualIncome().doubleValue(), "annualIncome", activeMatrix.getBands());
        double pDti = lookupPoints(request.debtToIncome().doubleValue(), "debtToIncome", activeMatrix.getBands());
        double pCreditMonths = lookupPoints(request.creditMonths().doubleValue(), "creditMonths", activeMatrix.getBands());
        double pDelinquencies = lookupPoints(request.numDelinquencies24m().doubleValue(), "numDelinquencies24m", activeMatrix.getBands());
        double pEmployment = lookupPoints(request.employmentYears().doubleValue(), "employmentYears", activeMatrix.getBands());

        // Normalized weight division to handle both 100-scale and 1.0-scale weights seamlessly
        double scaleFactor = weightSum; 
        double cIncome = pIncome * (wIncome / scaleFactor);
        double cDti = pDti * (wDti / scaleFactor);
        double cCreditMonths = pCreditMonths * (wCreditMonths / scaleFactor);
        double cDelinquencies = pDelinquencies * (wDelinquencies / scaleFactor);
        double cEmployment = pEmployment * (wEmployment / scaleFactor);

        double totalRiskScore = cIncome + cDti + cCreditMonths + cDelinquencies + cEmployment;
        double roundedScore = round(totalRiskScore, 2);
        double probability = round(roundedScore / 100.0, 6);

        // Populate breakdown audit map
        breakdown.put("annualIncome", buildRow(request.annualIncome().doubleValue(), pIncome, wIncome, wIncome / scaleFactor, cIncome));
        breakdown.put("debtToIncome", buildRow(request.debtToIncome().doubleValue(), pDti, wDti, wDti / scaleFactor, cDti));
        breakdown.put("creditMonths", buildRow(request.creditMonths().doubleValue(), pCreditMonths, wCreditMonths, wCreditMonths / scaleFactor, cCreditMonths));
        breakdown.put("numDelinquencies24m", buildRow(request.numDelinquencies24m().doubleValue(), pDelinquencies, wDelinquencies, wDelinquencies / scaleFactor, cDelinquencies));
        breakdown.put("employmentYears", buildRow(request.employmentYears().doubleValue(), pEmployment, wEmployment, wEmployment / scaleFactor, cEmployment));

        // Determine dynamic risk category based on database-configured thresholds
        String riskCategory;
        String recommendation;
        if (roundedScore <= activeMatrix.getLowRiskThreshold()) {
            riskCategory = "LOW";
            recommendation = "APPROVE (Automatic Auto-underwriting Cleared)";
        } else if (roundedScore <= activeMatrix.getMediumRiskThreshold()) {
            riskCategory = "MEDIUM";
            recommendation = "REFER TO MANUAL UNDERWRITING REVIEW";
        } else {
            riskCategory = "HIGH";
            recommendation = "REJECT (Automatic Risk Assessment Hard Stop)";
        }

        breakdown.put("_formulaTotalRiskScore", roundedScore);
        breakdown.put("_matrixVersion", activeMatrix.getVersion());
        breakdown.put("riskCategory", riskCategory);
        breakdown.put("recommendation", recommendation);

        Map<String, Object> features = featureMap(request);

        return new RiskScoreResponse(
                probability,
                roundedScore,
                features,
                "FORMULA",
                breakdown,
                riskCategory,
                roundedScore);
    }

    private static double lookupPoints(double value, String featureName, List<ScoringMatrixBand> bands) {
        List<ScoringMatrixBand> filtered = bands.stream()
                .filter(b -> featureName.equals(b.getFeatureName()))
                .toList();
        if (filtered.isEmpty()) {
            throw new IllegalStateException("No dynamic bands configured for feature: " + featureName);
        }
        for (ScoringMatrixBand band : filtered) {
            if (value >= band.getMinValue() && value <= band.getMaxValue()) {
                return band.getRiskPoints();
            }
        }
        // Fallback to highest band points if value overflows configured ranges
        return filtered.get(filtered.size() - 1).getRiskPoints();
    }

    private Map<String, Object> buildRow(double raw, double points, double weight, double normWeight, double contribution) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("rawValue", raw);
        r.put("bandRiskPoints", points);
        r.put("weight", weight);
        r.put("normalizedWeight", round(normWeight, 4));
        r.put("weightedContribution", round(contribution, 2));
        return r;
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

