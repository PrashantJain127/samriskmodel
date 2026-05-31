package com.samrisk.service;

import com.samrisk.api.RiskScoreRequest;
import com.samrisk.api.RiskScoreResponse;
import com.samrisk.config.SamRiskProperties;
import com.samrisk.data.model.ScoringMatrix;
import com.samrisk.data.model.ScoringMatrixBand;
import com.samrisk.service.formula.ConfigurableRiskFormulaEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConfigurableRiskFormulaEngine: Scorecard Calculation Tests")
class ConfigurableRiskFormulaEngineTest {

    @Mock
    private SamRiskProperties properties;

    @Mock
    private SamRiskProperties.FormulaProperties formulaProperties;

    @Mock
    private ScoringMatrixService scoringMatrixService;

    private ConfigurableRiskFormulaEngine engine;

    private ScoringMatrix sampleMatrix;

    @BeforeEach
    void setUp() {
        when(properties.getFormula()).thenReturn(formulaProperties);
        when(formulaProperties.isEnabled()).thenReturn(true);

        engine = new ConfigurableRiskFormulaEngine(properties, scoringMatrixService);
        sampleMatrix = buildSampleMatrix();
        when(scoringMatrixService.getActiveMatrix()).thenReturn(sampleMatrix);
    }

    // ======================================================================
    // Happy Path Tests
    // ======================================================================

    @Test
    @DisplayName("Should produce a valid score for a typical low-risk customer")
    void shouldScoreLowRiskCustomer() {
        // High income, low DTI, long credit, no delinquencies, long employment
        RiskScoreRequest request = new RiskScoreRequest(120000.0, 0.10, 84, 0, 10.0);
        RiskScoreResponse response = engine.score(request);

        assertNotNull(response);
        assertNotNull(response.riskScore0To100());
        assertTrue(response.riskScore0To100() >= 0 && response.riskScore0To100() <= 100,
                "Score must be in [0,100] range");
        // Probability must match score/100
        assertEquals(Math.round(response.riskScore0To100() / 100.0 * 1_000_000.0) / 1_000_000.0,
                response.riskProbability(), 0.0001);
    }

    @Test
    @DisplayName("Should produce a high-risk score for a risky customer profile")
    void shouldScoreHighRiskCustomer() {
        // Very low income, high DTI, no credit history, many delinquencies, no employment
        RiskScoreRequest request = new RiskScoreRequest(5000.0, 0.80, 3, 5, 0.5);
        RiskScoreResponse response = engine.score(request);

        assertNotNull(response);
        assertTrue(response.riskScore0To100() > 50.0, "High-risk customer should score above 50");
    }

    @Test
    @DisplayName("Should return scoring mode as FORMULA")
    void shouldReturnFormulaScoringMode() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.30, 36, 1, 3.0);
        RiskScoreResponse response = engine.score(request);

        assertEquals("FORMULA", response.scoringMode());
    }

    @Test
    @DisplayName("Should include a populated formulaBreakdown in response")
    void shouldIncludeFormulaBreakdown() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.30, 36, 1, 3.0);
        RiskScoreResponse response = engine.score(request);

        assertNotNull(response.formulaBreakdown());
        assertTrue(response.formulaBreakdown().containsKey("annualIncome"));
        assertTrue(response.formulaBreakdown().containsKey("debtToIncome"));
        assertTrue(response.formulaBreakdown().containsKey("_formulaTotalRiskScore"));
    }

    @Test
    @DisplayName("Should include riskCategory in breakdown")
    void shouldIncludeRiskCategory() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.30, 36, 1, 3.0);
        RiskScoreResponse response = engine.score(request);

        assertNotNull(response.formulaBreakdown());
        assertTrue(response.formulaBreakdown().containsKey("riskCategory"));
        String category = (String) response.formulaBreakdown().get("riskCategory");
        assertTrue(List.of("LOW", "MEDIUM", "HIGH").contains(category),
                "riskCategory must be one of LOW, MEDIUM, HIGH");
    }

    // ======================================================================
    // Edge Case Tests
    // ======================================================================

    @Test
    @DisplayName("Should handle maximum allowable input values without throwing")
    void shouldHandleMaximumValues() {
        RiskScoreRequest request = new RiskScoreRequest(9_999_999.0, 10.0, 999, 100, 40.0);
        assertDoesNotThrow(() -> engine.score(request));
    }

    @Test
    @DisplayName("Should throw when formula engine is disabled")
    void shouldThrowWhenFormulaDisabled() {
        when(formulaProperties.isEnabled()).thenReturn(false);
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.30, 36, 1, 3.0);
        assertThrows(IllegalStateException.class, () -> engine.score(request));
    }

    @Test
    @DisplayName("Should throw when no bands configured for a feature")
    void shouldThrowWhenNoBandsForFeature() {
        ScoringMatrix matrix = buildSampleMatrix();
        // Remove all annualIncome bands
        matrix.getBands().removeIf(b -> "annualIncome".equals(b.getFeatureName()));
        when(scoringMatrixService.getActiveMatrix()).thenReturn(matrix);

        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.30, 36, 1, 3.0);
        assertThrows(IllegalStateException.class, () -> engine.score(request));
    }

    // ======================================================================
    // Band Lookup Boundary Tests
    // ======================================================================

    @Test
    @DisplayName("Should assign low risk points for very high income")
    void shouldAssignCorrectBandForHighIncome() {
        // annualIncome=200000 should hit the >100000 band = 10 risk points
        RiskScoreRequest request = new RiskScoreRequest(200000.0, 0.10, 84, 0, 10.0);
        RiskScoreResponse response = engine.score(request);
        Map<String, Object> incomeBreakdown = (Map<String, Object>) response.formulaBreakdown().get("annualIncome");
        assertEquals(10.0, (Double) incomeBreakdown.get("bandRiskPoints"), 0.01);
    }

    @Test
    @DisplayName("Should assign high risk points for zero delinquencies")
    void shouldAssignCorrectBandForNoDelinquencies() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.20, 36, 0, 5.0);
        RiskScoreResponse response = engine.score(request);
        Map<String, Object> delinqBreakdown = (Map<String, Object>) response.formulaBreakdown().get("numDelinquencies24m");
        assertEquals(10.0, (Double) delinqBreakdown.get("bandRiskPoints"), 0.01);
    }

    // ======================================================================
    // Helpers
    // ======================================================================

    private ScoringMatrix buildSampleMatrix() {
        ScoringMatrix m = new ScoringMatrix();
        m.setVersion(1);
        m.setIncomeWeight(0.20);
        m.setDtiWeight(0.25);
        m.setCreditMonthsWeight(0.15);
        m.setCibilWeight(0.25);
        m.setEmploymentWeight(0.15);
        m.setLowRiskThreshold(30.0);
        m.setMediumRiskThreshold(70.0);
        m.setIsActive(true);

        List<ScoringMatrixBand> bands = new java.util.ArrayList<>();

        // annualIncome bands
        bands.add(makeBand("annualIncome", 0, 25000, 80));
        bands.add(makeBand("annualIncome", 25000.01, 50000, 50));
        bands.add(makeBand("annualIncome", 50000.01, 100000, 30));
        bands.add(makeBand("annualIncome", 100000.01, 9_999_999, 10));

        // debtToIncome bands
        bands.add(makeBand("debtToIncome", 0, 0.20, 10));
        bands.add(makeBand("debtToIncome", 0.2001, 0.40, 35));
        bands.add(makeBand("debtToIncome", 0.4001, 0.60, 60));
        bands.add(makeBand("debtToIncome", 0.6001, 999, 90));

        // creditMonths bands
        bands.add(makeBand("creditMonths", 0, 12, 80));
        bands.add(makeBand("creditMonths", 12.01, 36, 50));
        bands.add(makeBand("creditMonths", 36.01, 72, 30));
        bands.add(makeBand("creditMonths", 72.01, 9999, 10));

        // numDelinquencies24m bands
        bands.add(makeBand("numDelinquencies24m", 0, 0, 10));
        bands.add(makeBand("numDelinquencies24m", 1, 1, 40));
        bands.add(makeBand("numDelinquencies24m", 2, 3, 70));
        bands.add(makeBand("numDelinquencies24m", 4, 999, 100));

        // employmentYears bands
        bands.add(makeBand("employmentYears", 0, 1.0, 80));
        bands.add(makeBand("employmentYears", 1.01, 3.0, 50));
        bands.add(makeBand("employmentYears", 3.01, 6.0, 25));
        bands.add(makeBand("employmentYears", 6.01, 999, 10));

        m.setBands(bands);
        return m;
    }

    private ScoringMatrixBand makeBand(String feature, double min, double max, double points) {
        ScoringMatrixBand b = new ScoringMatrixBand();
        b.setFeatureName(feature);
        b.setMinValue(min);
        b.setMaxValue(max);
        b.setRiskPoints(points);
        return b;
    }
}
