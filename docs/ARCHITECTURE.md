# SamRisk Platform Architecture

This document provides a comprehensive analysis of the **SamRisk** dual-engine credit assessment platform. It serves as an authoritative reference for senior engineers and software architects.

---

## 1. Business Problem & Solution Overview

### The Business Challenge
In a modern credit-granting or lending ecosystem (such as the parent Lending Management System **SamLMS**), evaluating borrower default risk before dispersing capital is paramount. However, traditional scoring systems are often rigid, rely on static configs, or introduce single points of failure. 

### The Solution
**SamRisk** addresses this by providing a robust, extensible, and high-performance risk evaluation platform. It utilizes a **dual-engine decisioning approach**:
1. **Mathematical Scorecard Engine (FORMULA)**: A customizable, business-rules-driven scorecard mapping credit parameters (such as annual income, debt-to-income ratio, delinquencies, and credit vintage) into weighted risk points. It operates with zero external network overhead directly in Java.
2. **Machine Learning Sidecar Engine (ML)**: A Python microservice executing a Scikit-Learn Gradient Boosting Classifier that returns risk probabilities trained on historical customer patterns.
3. **Hybrid Mode (HYBRID)**: Blends the scorecard logic and the ML model outputs via dynamic weighted linear models.

---

## 2. Platform Architecture

SamRisk employs a **Modular Layered Architecture** for the Java Spring Boot starter and standalone applications, combined with a **Sidecar Microservice Pattern** for the Python machine learning stack.

### Component Map
```mermaid
graph TD
    subgraph Spring Boot Platform / Standalone App [Port 8081]
        Web[samrisk-web: Rest Controllers & Exception Advice]
        Service[samrisk-service: Orchestrator, Formula Engine & Matrix Service]
        Data[samrisk-data: JPA Entities & Raw SQL Income Lookup]
        API[samrisk-api: Shared JSON Contracts & DTOs]
    end

    subgraph Python Sidecar Microservice [Port 8765]
        Python[risk-scoring-sklearn: Flask App]
    end

    Web --> Service
    Service --> Data
    Service --> API
    Service -- RestTemplate over HTTP (with timeouts) --> Python
```

### Module Responsibilities

| Maven Module | Responsibility | Criticality |
| :--- | :--- | :--- |
| **`samrisk-api`** | Standardized JSON request/response contracts (`RiskScoreRequest`, `RiskScoreResponse`). | Core dependency for all modules |
| **`samrisk-data`** | Persistence mapping, Composite Index optimization, JPA access, and dynamic raw SQL income lookup fallbacks. | Database integration |
| **`samrisk-service`** | Score calculation calculations, active matrix cache/lookup, sidecar REST bridge communication, input validations, and orchestrations. | Core business engine |
| **`samrisk-web`** | REST controllers, sanitized error interceptors (`GlobalExceptionHandler`), liveness checkers (`/health`). | Web entry points |
| **`samrisk-starter`** | Spring AutoConfiguration triggers that scan packages, register rest templates, and bind environment parameters. | LMS dependency starter |
| **`samrisk-app`** | Stands up independent microservice executable bindings on port `8081`. | Deployment shell |

---

## 3. Modular Dependency Graph
```mermaid
graph TD
    samrisk-starter --> samrisk-web
    samrisk-web --> samrisk-service
    samrisk-service --> samrisk-data
    samrisk-service --> samrisk-api
    samrisk-data --> samrisk-api
    samrisk-app --> samrisk-starter
```

---

## 4. End-to-End Request & Data Flow
The sequence flow below traces how an underwriting request propagates through the platform:

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant Controller as RiskScoringController
    participant Validator as RiskValidator
    participant Mapper as RiskFeatureMapper
    participant Orchestrator as RiskScoringOrchestrator
    participant FormulaEngine as ConfigurableRiskFormulaEngine
    participant MLBridge as MlRiskScoringBridge
    participant MLServer as Python Flask App (Sidecar)

    Client->>Controller: POST /score/customer/{customerId}
    activate Controller
    
    Controller->>Mapper: toScoreRequest(customerId)
    activate Mapper
    Note over Mapper: Fetch income/profile & latest credit history snapshot from DB
    Mapper-->>Controller: RiskScoreRequest (Raw features)
    deactivate Mapper

    Controller->>Validator: validate(features)
    activate Validator
    Note over Validator: Enforce values >= 0, check ranges
    Validator-->>Controller: Validation OK
    deactivate Validator

    Controller->>Orchestrator: score(features)
    activate Orchestrator

    alt Mode = FORMULA
        Orchestrator->>FormulaEngine: score(features)
        FormulaEngine-->>Orchestrator: RiskScoreResponse (Formula total & breakdown)
    else Mode = ML
        Orchestrator->>MLBridge: score(features)
        MLBridge->>MLServer: POST /v1/score
        MLServer-->>MLBridge: ML riskProbability
        MLBridge-->>Orchestrator: RiskScoreResponse (ML details)
    else Mode = HYBRID
        Orchestrator->>FormulaEngine: score(features)
        Orchestrator->>MLBridge: score(features)
        MLBridge->>MLServer: POST /v1/score
        MLServer-->>MLBridge: ML riskProbability
        Note over Orchestrator: Average scores: (ML * wML) + (Formula * wFormula)
    end

    Orchestrator-->>Controller: Combined RiskScoreResponse
    deactivate Orchestrator
    Controller-->>Client: CustomerRiskScoreResponse
    deactivate Controller
```

---

## 5. Technology Stack
- **Backend Framework**: Java 21, Spring Boot 3.2.0, Spring Data JPA (Hibernate)
- **Database**: MySQL, Flyway migrations
- **Machine Learning Sidecar**: Python 3.12, Scikit-Learn, Pandas, Flask, Joblib
- **Testing Engine**: JUnit 5, Mockito, MockMVC, Python `unittest`
- **Dashboard UI**: HSL-Tailored CSS, HTML5, Vanilla JavaScript, Lucide Icons, SVG
