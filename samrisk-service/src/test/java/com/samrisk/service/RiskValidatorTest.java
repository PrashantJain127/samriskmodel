package com.samrisk.service;

import com.samrisk.api.RiskScoreRequest;
import com.samrisk.config.SamRiskProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("RiskValidator: Input Validation Tests")
class RiskValidatorTest {

    private RiskValidator validator;

    @BeforeEach
    void setUp() {
        validator = new RiskValidator();
    }

    // ======================================================================
    // Valid Request Tests
    // ======================================================================

    @Test
    @DisplayName("Should pass validation for a valid complete request")
    void shouldPassForValidRequest() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.35, 36, 0, 5.0);
        assertDoesNotThrow(() -> validator.validate(request));
    }

    @Test
    @DisplayName("Should pass for boundary income value of zero")
    void shouldPassForZeroIncome() {
        RiskScoreRequest request = new RiskScoreRequest(0.0, 0.0, 0, 0, 0.0);
        assertDoesNotThrow(() -> validator.validate(request));
    }

    // ======================================================================
    // Null Input Tests
    // ======================================================================

    @Test
    @DisplayName("Should throw for null request body")
    void shouldThrowForNullRequest() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(null));
        assertTrue(ex.getMessage().contains("null"));
    }

    @Test
    @DisplayName("Should throw for missing annualIncome")
    void shouldThrowForNullAnnualIncome() {
        RiskScoreRequest request = new RiskScoreRequest(null, 0.35, 36, 0, 5.0);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(request));
        assertTrue(ex.getMessage().contains("annualIncome"));
    }

    @Test
    @DisplayName("Should throw for missing debtToIncome")
    void shouldThrowForNullDebtToIncome() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, null, 36, 0, 5.0);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(request));
        assertTrue(ex.getMessage().contains("debtToIncome"));
    }

    @Test
    @DisplayName("Should throw for missing creditMonths")
    void shouldThrowForNullCreditMonths() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.35, null, 0, 5.0);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(request));
        assertTrue(ex.getMessage().contains("creditMonths"));
    }

    @Test
    @DisplayName("Should throw for missing numDelinquencies24m")
    void shouldThrowForNullDelinquencies() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.35, 36, null, 5.0);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(request));
        assertTrue(ex.getMessage().contains("numDelinquencies24m"));
    }

    @Test
    @DisplayName("Should throw for missing employmentYears")
    void shouldThrowForNullEmploymentYears() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.35, 36, 0, null);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(request));
        assertTrue(ex.getMessage().contains("employmentYears"));
    }

    // ======================================================================
    // Negative Value Tests
    // ======================================================================

    @Test
    @DisplayName("Should throw for negative annualIncome")
    void shouldThrowForNegativeIncome() {
        RiskScoreRequest request = new RiskScoreRequest(-1000.0, 0.35, 36, 0, 5.0);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(request));
        assertTrue(ex.getMessage().contains("negative"));
    }

    @Test
    @DisplayName("Should throw for negative debtToIncome ratio")
    void shouldThrowForNegativeDti() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, -0.1, 36, 0, 5.0);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(request));
        assertTrue(ex.getMessage().contains("negative"));
    }

    @Test
    @DisplayName("Should throw for negative creditMonths")
    void shouldThrowForNegativeCreditMonths() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.35, -6, 0, 5.0);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(request));
        assertTrue(ex.getMessage().contains("negative"));
    }

    @Test
    @DisplayName("Should throw for negative numDelinquencies24m")
    void shouldThrowForNegativeDelinquencies() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.35, 36, -1, 5.0);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(request));
        assertTrue(ex.getMessage().contains("negative"));
    }

    @Test
    @DisplayName("Should throw for negative employmentYears")
    void shouldThrowForNegativeEmploymentYears() {
        RiskScoreRequest request = new RiskScoreRequest(60000.0, 0.35, 36, 0, -1.0);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validate(request));
        assertTrue(ex.getMessage().contains("negative"));
    }

    // ======================================================================
    // Matrix Weight Validation Tests
    // ======================================================================

    @Test
    @DisplayName("Should throw if total matrix weights do not equal 1.0")
    void shouldThrowForInvalidMatrixWeightSum() {
        SamRiskProperties.ParameterRule r1 = new SamRiskProperties.ParameterRule();
        r1.setFeature("annualIncome");
        r1.setWeight(0.5);
        r1.setBands(java.util.List.of());

        SamRiskProperties.ParameterRule r2 = new SamRiskProperties.ParameterRule();
        r2.setFeature("debtToIncome");
        r2.setWeight(0.8);  // 0.5 + 0.8 = 1.3 — invalid
        r2.setBands(java.util.List.of());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> validator.validateMatrix(java.util.List.of(r1, r2)));
        assertTrue(ex.getMessage().contains("weight"));
    }

    @Test
    @DisplayName("Should pass for matrix weights summing to 1.0")
    void shouldPassForValidMatrixWeightSum() {
        SamRiskProperties.ParameterRule r1 = new SamRiskProperties.ParameterRule();
        r1.setFeature("annualIncome");
        r1.setWeight(0.5);

        SamRiskProperties.Band b1 = new SamRiskProperties.Band();
        b1.setMaxValue(999999);
        b1.setRiskPoints(50);
        r1.setBands(java.util.List.of(b1));

        SamRiskProperties.ParameterRule r2 = new SamRiskProperties.ParameterRule();
        r2.setFeature("debtToIncome");
        r2.setWeight(0.5);
        r2.setBands(java.util.List.of(b1));

        assertDoesNotThrow(() -> validator.validateMatrix(java.util.List.of(r1, r2)));
    }
}
