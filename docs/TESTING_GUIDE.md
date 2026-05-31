# SamRisk Testing & Verification Guide

This document details how to run automated verification, checks, and test coverage parameters for the **SamRisk** platform.

---

## 1. Automated Test Structure

We have implemented comprehensive, automated test structures covering unit calculations, boundaries, integration APIs, dynamic configurations, and Python Flask microservices.

### Maven Test Location Matrix
- **Unit Tests**:
  - `samrisk-service/src/test/java/com/samrisk/service/RiskValidatorTest.java`: Boundary checks, null inputs, negative parameters.
  - `samrisk-service/src/test/java/com/samrisk/service/ConfigurableRiskFormulaEngineTest.java`: Dynamic scorecard range mapping, category classifications.
  - `samrisk-service/src/test/java/com/samrisk/service/ScoringMatrixServiceTest.java`: Matrix CRUD, version rollovers, rollback actions.
- **Integration Tests**:
  - `samrisk-web/src/test/java/com/samrisk/web/RiskScoringControllerTest.java`: Integrations, mock databases, HTTP status handlers.
- **Python Sidecar Tests**:
  - `risk-scoring-sklearn/tests/test_api.py`: Automated model training sequences, sidecar liveness endpoints, prediction outputs.

---

## 2. Test Execution Commands

### Executing Java Maven Test Suites
Ensure you are in the workspace root directory and execute:
```powershell
# Run the complete automated test suite across all sub-modules
mvn clean test
```

To run a specific module test suite directly:
```powershell
mvn -pl samrisk-service test
```

### Executing Python Microservice Test Suite
Navigate to the Python sidecar directory and activate your virtual environment:
```powershell
cd risk-scoring-sklearn
python -m unittest tests/test_api.py -v
```

---

## 3. Important Verification Scenarios Covered

1. **Self-Healing Model Loading**: If `risk_pipeline.joblib` is deleted, starting the sidecar tests automatically calls `train.py`, generates the Gradient Boosting classifier artifact, and loads it successfully.
2. **Network Resilience & Timeouts**: Ensures connection limits (3000ms read/connection timeout) prevent infinite socket-blocking.
3. **Regex Whitelisting (SQL Injection Prevention)**: Verifies alphanumeric validations reject malicious parameters in dynamically parsed database configurations.
4. **Invalid Matrix Scorecards**: Checks that creating configuration scorecards with weights not summing to exactly `1.0` or `100.0` triggers validation errors and aborts transactions.
5. **Robust Error Conversions**: Verifies that division by zero, missing payload arguments, or service connection timeouts return clean HTTP status codes (400, 422, 502, 503) instead of internal logs.

---

## 4. Known Limitations
- **H2 In-Memory DB Testing**: The database tests mock JPA repository layers. If executing integration tests against H2, ensure standard SQL syntax matches raw native query overrides.
- **Microservice Mocking**: Java integration test layers mock sidecar responses using Mockito to remain independent of local active Python environments.
