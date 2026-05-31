package com.samrisk.web;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import com.samrisk.api.BureauSnapshotUpsertRequest;
import com.samrisk.api.CustomerRiskProfileUpsertRequest;
import com.samrisk.api.CustomerRiskScoreResponse;
import com.samrisk.api.RiskScoreRequest;
import com.samrisk.api.RiskScoreResponse;
import com.samrisk.data.model.BureauSnapshot;
import com.samrisk.data.model.CustomerRiskProfile;
import com.samrisk.service.RiskDataService;
import com.samrisk.service.RiskFeatureIncompleteException;
import com.samrisk.service.RiskFeatureMapper;
import com.samrisk.service.RiskScoringOrchestrator;
import com.samrisk.service.RiskValidator;
import com.samrisk.service.MlRiskScoringBridge;
import com.samrisk.service.ScoringMatrixService;
import com.samrisk.data.model.ScoringMatrix;

@RestController
@RequestMapping("${samrisk.api.base-path:/lms/v2/risk}")
@ConditionalOnProperty(name = "samrisk.api.enabled", havingValue = "true", matchIfMissing = true)
public class RiskScoringController {

    private final RiskScoringOrchestrator riskScoringOrchestrator;
    private final RiskFeatureMapper riskFeatureMapper;
    private final RiskDataService riskDataService;
    private final RiskValidator riskValidator;
    private final JdbcTemplate jdbcTemplate;
    private final MlRiskScoringBridge mlBridge;
    private final ScoringMatrixService scoringMatrixService;

    public RiskScoringController(
            RiskScoringOrchestrator riskScoringOrchestrator,
            RiskFeatureMapper riskFeatureMapper,
            RiskDataService riskDataService,
            RiskValidator riskValidator,
            JdbcTemplate jdbcTemplate,
            MlRiskScoringBridge mlBridge,
            ScoringMatrixService scoringMatrixService) {
        this.riskScoringOrchestrator = riskScoringOrchestrator;
        this.riskFeatureMapper = riskFeatureMapper;
        this.riskDataService = riskDataService;
        this.riskValidator = riskValidator;
        this.jdbcTemplate = jdbcTemplate;
        this.mlBridge = mlBridge;
        this.scoringMatrixService = scoringMatrixService;
    }


    /** Unified health check endpoint with deep dependency auditing. */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> getHealth() {
        Map<String, Object> health = new LinkedHashMap<>();
        
        boolean dbUp = false;
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            dbUp = (result != null && result == 1);
        } catch (Exception e) {
            // DB is Down
        }
        
        boolean mlUp = mlBridge.checkSidecarHealth();
        
        health.put("application", "UP");
        health.put("database", dbUp ? "UP" : "DOWN");
        health.put("pythonModel", mlUp ? "UP" : "DOWN");
        health.put("version", "1.0.0");
        
        HttpStatus status = (dbUp && (!riskScoringOrchestrator.getMode().name().contains("ML") || mlUp)) 
                ? HttpStatus.OK 
                : HttpStatus.SERVICE_UNAVAILABLE;
                
        return new ResponseEntity<>(health, status);
    }

    /** Active scoring mode and matrix bands (from configuration). */

    @GetMapping("/config/formula")
    public ResponseEntity<?> getFormulaConfig() {
        return ResponseEntity.ok(riskScoringOrchestrator.getFormulaConfig());
    }

    @PostMapping("/score")
    public ResponseEntity<?> score(@RequestBody RiskScoreRequest request) {
        riskValidator.validate(request);
        return scoreWithRequest(request);
    }

    @PostMapping("/score/customer/{customerId}")
    public ResponseEntity<?> scoreCustomer(@PathVariable String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("customerId is required and cannot be empty.");
        }
        if (!riskScoringOrchestrator.isScoringAvailable()) {
            return serviceUnavailable();
        }
        RiskScoreRequest features = riskFeatureMapper.toScoreRequest(customerId);
        riskValidator.validate(features);
        RiskScoreResponse score = riskScoringOrchestrator.score(features);
        return ResponseEntity.ok(new CustomerRiskScoreResponse(customerId, features, score));
    }

    @GetMapping("/features/customer/{customerId}")
    public ResponseEntity<?> previewFeatures(@PathVariable String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("customerId is required and cannot be empty.");
        }
        return ResponseEntity.ok(riskFeatureMapper.toScoreRequest(customerId));
    }

    @PutMapping("/customer-profile")
    public ResponseEntity<CustomerRiskProfile> upsertCustomerProfile(
            @RequestBody CustomerRiskProfileUpsertRequest request) {
        if (request.customerId() == null || request.customerId().isBlank()) {
            throw new IllegalArgumentException("customerId is required and cannot be empty.");
        }
        if (request.annualIncome() != null && request.annualIncome() < 0) {
            throw new IllegalArgumentException("annualIncome cannot be negative.");
        }
        if (request.employmentYears() != null && request.employmentYears() < 0) {
            throw new IllegalArgumentException("employmentYears cannot be negative.");
        }
        return ResponseEntity.ok(riskDataService.upsertProfile(request));
    }

    @PostMapping("/bureau-snapshot")
    public ResponseEntity<?> saveBureauSnapshot(@RequestBody BureauSnapshotUpsertRequest request) {
        if (request.customerId() == null || request.customerId().isBlank()) {
            throw new IllegalArgumentException("customerId is required and cannot be empty.");
        }
        if (request.creditMonths() == null) {
            throw new IllegalArgumentException("creditMonths is required and cannot be null.");
        }
        if (request.creditMonths() < 0) {
            throw new IllegalArgumentException("creditMonths cannot be negative.");
        }
        if (request.numDelinquencies24m() != null && request.numDelinquencies24m() < 0) {
            throw new IllegalArgumentException("numDelinquencies24m cannot be negative.");
        }
        if (request.totalMonthlyObligations() != null && request.totalMonthlyObligations().doubleValue() < 0) {
            throw new IllegalArgumentException("totalMonthlyObligations cannot be negative.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(riskDataService.saveBureauSnapshot(request));
    }

    @GetMapping("/matrix/active")
    public ResponseEntity<ScoringMatrix> getActiveMatrix() {
        return ResponseEntity.ok(scoringMatrixService.getActiveMatrix());
    }

    @GetMapping("/matrix/history")
    public ResponseEntity<List<ScoringMatrix>> getMatrixHistory() {
        return ResponseEntity.ok(scoringMatrixService.getHistory());
    }

    @GetMapping("/matrix/version/{version}")
    public ResponseEntity<ScoringMatrix> getMatrixByVersion(@PathVariable Integer version) {
        return ResponseEntity.ok(scoringMatrixService.getMatrixByVersion(version)
                .orElseThrow(() -> new IllegalArgumentException("Scoring matrix version " + version + " does not exist.")));
    }

    @PostMapping("/matrix")
    public ResponseEntity<ScoringMatrix> saveNewMatrix(@RequestBody ScoringMatrix matrix) {
        return ResponseEntity.ok(scoringMatrixService.saveNewMatrix(matrix));
    }

    @PostMapping("/matrix/rollback/{version}")
    public ResponseEntity<ScoringMatrix> rollbackToVersion(@PathVariable Integer version) {
        return ResponseEntity.ok(scoringMatrixService.rollbackToVersion(version));
    }

    private ResponseEntity<?> scoreWithRequest(RiskScoreRequest request) {
        if (!riskScoringOrchestrator.isScoringAvailable()) {
            return serviceUnavailable();
        }
        return ResponseEntity.ok(riskScoringOrchestrator.score(request));
    }

    private ResponseEntity<String> serviceUnavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(
                        "Risk scoring unavailable. Enable samrisk.formula.enabled and/or "
                                + "samrisk.scoring.ml-enabled (mode="
                                + riskScoringOrchestrator.getMode()
                                + ").");
    }
}


