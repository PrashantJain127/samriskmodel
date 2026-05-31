package com.samrisk.web;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

@RestController
@RequestMapping("${samrisk.api.base-path:/lms/v2/risk}")
@ConditionalOnProperty(name = "samrisk.api.enabled", havingValue = "true", matchIfMissing = true)
public class RiskScoringController {

    private final RiskScoringOrchestrator riskScoringOrchestrator;
    private final RiskFeatureMapper riskFeatureMapper;
    private final RiskDataService riskDataService;

    public RiskScoringController(
            RiskScoringOrchestrator riskScoringOrchestrator,
            RiskFeatureMapper riskFeatureMapper,
            RiskDataService riskDataService) {
        this.riskScoringOrchestrator = riskScoringOrchestrator;
        this.riskFeatureMapper = riskFeatureMapper;
        this.riskDataService = riskDataService;
    }

    /** Active scoring mode and matrix bands (from configuration). */
    @GetMapping("/config/formula")
    public ResponseEntity<?> getFormulaConfig() {
        return ResponseEntity.ok(riskScoringOrchestrator.getFormulaConfig());
    }

    @PostMapping("/score")
    public ResponseEntity<?> score(@RequestBody RiskScoreRequest request) {
        return scoreWithRequest(request);
    }

    @PostMapping("/score/customer/{customerId}")
    public ResponseEntity<?> scoreCustomer(@PathVariable String customerId) {
        if (!riskScoringOrchestrator.isScoringAvailable()) {
            return serviceUnavailable();
        }
        try {
            RiskScoreRequest features = riskFeatureMapper.toScoreRequest(customerId);
            RiskScoreResponse score = riskScoringOrchestrator.score(features);
            return ResponseEntity.ok(new CustomerRiskScoreResponse(customerId, features, score));
        } catch (RiskFeatureIncompleteException e) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(e.getMessage());
        } catch (IllegalStateException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(e.getMessage());
        }
    }

    @GetMapping("/features/customer/{customerId}")
    public ResponseEntity<?> previewFeatures(@PathVariable String customerId) {
        try {
            return ResponseEntity.ok(riskFeatureMapper.toScoreRequest(customerId));
        } catch (RiskFeatureIncompleteException e) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(e.getMessage());
        }
    }

    @PutMapping("/customer-profile")
    public ResponseEntity<CustomerRiskProfile> upsertCustomerProfile(
            @RequestBody CustomerRiskProfileUpsertRequest request) {
        if (request.customerId() == null || request.customerId().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(riskDataService.upsertProfile(request));
    }

    @PostMapping("/bureau-snapshot")
    public ResponseEntity<?> saveBureauSnapshot(@RequestBody BureauSnapshotUpsertRequest request) {
        if (request.customerId() == null || request.customerId().isBlank()) {
            return ResponseEntity.badRequest().body("customerId is required");
        }
        if (request.creditMonths() == null) {
            return ResponseEntity.badRequest().body("creditMonths is required");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(riskDataService.saveBureauSnapshot(request));
    }

    private ResponseEntity<?> scoreWithRequest(RiskScoreRequest request) {
        if (!riskScoringOrchestrator.isScoringAvailable()) {
            return serviceUnavailable();
        }
        try {
            return ResponseEntity.ok(riskScoringOrchestrator.score(request));
        } catch (IllegalStateException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(e.getMessage());
        }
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
