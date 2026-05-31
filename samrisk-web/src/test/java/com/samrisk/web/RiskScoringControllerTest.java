package com.samrisk.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import com.samrisk.api.RiskScoreRequest;
import com.samrisk.api.RiskScoreResponse;
import com.samrisk.data.model.ScoringMatrix;
import com.samrisk.service.RiskDataService;
import com.samrisk.service.RiskFeatureMapper;
import com.samrisk.service.RiskScoringOrchestrator;
import com.samrisk.service.RiskValidator;
import com.samrisk.service.MlRiskScoringBridge;
import com.samrisk.service.ScoringMatrixService;

@WebMvcTest(RiskScoringController.class)
@ContextConfiguration(classes = {RiskScoringController.class, GlobalExceptionHandler.class})
@DisplayName("RiskScoringController: REST API Integration & Exception Handling Tests")
class RiskScoringControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RiskScoringOrchestrator riskScoringOrchestrator;

    @MockBean
    private RiskFeatureMapper riskFeatureMapper;

    @MockBean
    private RiskDataService riskDataService;

    @MockBean
    private RiskValidator riskValidator;

    @MockBean
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private MlRiskScoringBridge mlBridge;

    @MockBean
    private ScoringMatrixService scoringMatrixService;

    @Test
    @DisplayName("GET /health should return 200 OK when database and sidecar are healthy")
    void shouldReturnHealthyStatus() throws Exception {
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);
        when(mlBridge.checkSidecarHealth()).thenReturn(true);
        when(riskScoringOrchestrator.getMode()).thenReturn(com.samrisk.service.RiskScoringOrchestrator.ScoringMode.FORMULA);

        mockMvc.perform(get("/lms/v2/risk/health")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"))
                .andExpect(jsonPath("$.pythonModel").value("UP"));
    }

    @Test
    @DisplayName("GET /health should return 503 SERVICE_UNAVAILABLE when database query fails")
    void shouldReturnUnhealthyWhenDbFails() throws Exception {
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenThrow(new RuntimeException("DB Connection Timeout"));
        when(mlBridge.checkSidecarHealth()).thenReturn(true);
        when(riskScoringOrchestrator.getMode()).thenReturn(com.samrisk.service.RiskScoringOrchestrator.ScoringMode.FORMULA);

        mockMvc.perform(get("/lms/v2/risk/health")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.database").value("DOWN"));
    }

    @Test
    @DisplayName("POST /score should return 400 BAD_REQUEST when input validation fails")
    void shouldReturnBadRequestOnValidationFailure() throws Exception {
        // Mock validation rule to throw an exception
        org.mockito.doThrow(new IllegalArgumentException("Annual income cannot be negative."))
                .when(riskValidator).validate(any());

        String requestJson = "{\"annualIncome\":-50000,\"debtToIncome\":0.35,\"creditMonths\":36,\"numDelinquencies24m\":0,\"employmentYears\":5.0}";

        mockMvc.perform(post("/lms/v2/risk/score")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value("Annual income cannot be negative."));
    }

    @Test
    @DisplayName("GET /matrix/active should return current active matrix metadata")
    void shouldReturnActiveMatrix() throws Exception {
        ScoringMatrix sample = new ScoringMatrix();
        sample.setVersion(3);
        sample.setIsActive(true);
        sample.setCibilWeight(0.20);
        sample.setIncomeWeight(0.20);
        sample.setDtiWeight(0.20);
        sample.setCreditMonthsWeight(0.20);
        sample.setEmploymentWeight(0.20);
        sample.setLowRiskThreshold(35.0);
        sample.setMediumRiskThreshold(70.0);

        when(scoringMatrixService.getActiveMatrix()).thenReturn(sample);

        mockMvc.perform(get("/lms/v2/risk/matrix/active")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(3))
                .andExpect(jsonPath("$.isActive").value(true));
    }
}
