# SamRisk Technical Code Walkthrough

This document traces the exact step-by-step execution path of a customer risk-scoring request through the platform codebase. It maps out where features are fetched, validated, mapped, computed, and returned.

---

## The Execution Pipeline

```
  [HTTP POST Request]
          │
          ▼
1. RiskScoringController.java ──────► Inject payload and customer properties
          │
          ▼
2. RiskFeatureMapper.java ──────────► Query profile details & fallback SQL lookups
          │
          ▼
3. RiskValidator.java ──────────────► Enforce boundary constraints (>= 0)
          │
          ▼
4. RiskScoringOrchestrator.java ────► Select scoring mode & delegate tasks
          │
          ▼
5. ConfigurableRiskFormulaEngine ───► Fetch active DB matrix bands, calculate sum
          │
          ▼
6. GlobalExceptionHandler.java ─────► Intercept & sanitize any runtime errors
```

---

## 1. Web Entry Point (`RiskScoringController.java`)
- **File Location**: [RiskScoringController.java](file:///c:/_Personal/Prashant/samriskmodel/samrisk-web/src/main/java/com/samrisk/web/RiskScoringController.java)
- **Action**: Intercepts requests on endpoint `/score/customer/{customerId}`. 
- **Method Traced**:
  ```java
  @PostMapping("/score/customer/{customerId}")
  public ResponseEntity<?> scoreCustomer(@PathVariable String customerId) {
      ...
      RiskScoreRequest features = riskFeatureMapper.toScoreRequest(customerId);
      riskValidator.validate(features);
      RiskScoreResponse score = riskScoringOrchestrator.score(features);
      return ResponseEntity.ok(new CustomerRiskScoreResponse(customerId, features, score));
  }
  ```

---

## 2. Feature Mapping & Synthesizing (`RiskFeatureMapper.java`)
- **File Location**: `samrisk-service/src/main/java/com/samrisk/service/RiskFeatureMapper.java`
- **Action**: Orchestrates calls to database layers to build a complete request mapping contract.
- **Path Traced**:
  1. Retrieves customer financial profile from the database (`CustomerRiskProfile`).
  2. If the declared annual income is empty/missing, falls back to a direct, validated raw SQL database query (`JdbcCustomerIncomeLookup.java`) inside the host LMS tables.
  3. Pulls the latest bureau credit inquiry snapshot (`bureau_snapshot`) from history records.
  4. Resolves missing values dynamically (e.g., if DTI is null, calculates DTI ratio as `totalMonthlyObligations / (annualIncome / 12)`).

---

## 3. Strict Request Validation (`RiskValidator.java`)
- **File Location**: `samrisk-service/src/main/java/com/samrisk/service/RiskValidator.java`
- **Action**: Enforces that input parameters conform to core banking and underwriting standards.
- **Checks Performed**:
  - Enforces that no parameter values (income, DTI ratio, delinquencies, credit duration, employment tenure) are negative.
  - Rejects null request payloads and missing required elements.
  - Ensures matrix weights configured by business users sum up to exactly `1.0` or `100.0` within precision thresholds before activation.

---

## 4. Logical Engine Routing (`RiskScoringOrchestrator.java`)
- **File Location**: `samrisk-service/src/main/java/com/samrisk/service/RiskScoringOrchestrator.java`
- **Action**: Decides whether calculations execute offline, online via Machine Learning, or mixed.
- **Switch Case Flow**:
  - `FORMULA`: Delegates purely to Java scorecard engines.
  - `ML`: Converts JSON profiles and forwards payloads to sidecar (`MlRiskScoringBridge.java`) to hit Scikit-Learn endpoints on port `8765`.
  - `HYBRID`: Triggers calculations on both pipelines and computes a blended, weighted score:
    $$\text{Final Score} = (\text{ML Score} \times w_{\text{ML}}) + (\text{Formula Score} \times w_{\text{Formula}})$$

---

## 5. Dynamic Mathematical Scorecard Engine (`ConfigurableRiskFormulaEngine.java`)
- **File Location**: `samrisk-service/src/main/java/com/samrisk/service/formula/ConfigurableRiskFormulaEngine.java`
- **Action**: Pulls active DB scoring parameters and performs mathematical scoring.
- **Step-by-step Algorithm**:
  1. Requests active configuration: `scoringMatrixService.getActiveMatrix()`.
  2. Extracts parameter weights (`cibilWeight`, `incomeWeight`, etc.) and filtered bands.
  3. Executes a range boundary lookup for each feature (e.g., `value >= min && value <= max`).
  4. Returns risk points assigned to that band.
  5. Multiplies risk points by normalized parameter weights to resolve weighted contribution.
  6. Accumulates overall risk score.
  7. Classifies final risk ranges (`LOW`, `MEDIUM`, `HIGH`) based on database threshold limits:
     - `Score <= lowRiskThreshold` $\rightarrow$ `LOW`
     - `Score <= mediumRiskThreshold` $\rightarrow$ `MEDIUM`
     - `Score > mediumRiskThreshold` $\rightarrow$ `HIGH`

---

## 6. Central Error Interceptor (`GlobalExceptionHandler.java`)
- **File Location**: [GlobalExceptionHandler.java](file:///c:/_Personal/Prashant/samriskmodel/samrisk-web/src/main/java/com/samrisk/web/GlobalExceptionHandler.java)
- **Action**: Catches, logs, and transforms raw Java exceptions (`IllegalStateException`, validation failures, database timeouts) into structured, developer-friendly JSON format containing clear timestamps and custom error codes.
