# SamRisk Operations & User Guide

This guide details how to configure, run, and interact with the **SamRisk** platform, including local runtime configuration, Docker containers, matrix management operations, and dashboard control panel simulator usage.

---

## 1. Environment Setup

### Prerequisites
- **Java**: JDK 21
- **Python**: Python 3.10+ (for ML sidecar)
- **Maven**: Maven 3.8+ (for building Java modules)
- **Database**: MySQL 8.x running locally or via Docker
- **Docker**: Docker and Docker Compose (optional for containerized deployments)

### Externalizing Configurations
Create a `.env` file in the root directory (use `.env.example` as a template):
```properties
PORT=8081
SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/samlms?useSSL=false&allowPublicKeyRetrieval=true
SPRING_DATASOURCE_USERNAME=samlms
SPRING_DATASOURCE_PASSWORD=yourpassword
SAMRISK_API_ENABLED=true
SAMRISK_SCORING_MODE=FORMULA
SAMRISK_SCORING_ML_ENABLED=true
SAMRISK_SCORING_BASE_URL=http://localhost:8765
```

---

## 2. Running Locally

### Step 1: Initialize Database Schema
Flyway will automatically generate database schemas and populate initial configuration parameters (Version 1 Active Matrix) when the Java application runs. Ensure the MySQL database exists matching `samlms` schema name.

### Step 2: Start the Python ML Sidecar
Navigate to the sidecar folder, prepare the dependencies, and launch:
```powershell
cd risk-scoring-sklearn
pip install -r requirements.txt

# Run automatic self-healing training to produce the joblib artifact
python -m src.train

# Spin up the Flask API server
python -m src.api_server
```
The ML sidecar is active on `http://localhost:8765`.

### Step 3: Launch standalone Java Platform
Return to root workspace folder and launch using Maven:
```powershell
mvn clean install
mvn -pl samrisk-app spring-boot:run
```
The standalone Spring application is now listening on `http://localhost:8081`.

---

## 3. Containerized Setup (Docker Compose)
We provide a unified orchestrator compose stack that builds and spins up components:
```bash
docker compose up --build -d
```
This builds the Python Flask microservice sidecar, mounts volume stores, trains parameters, and serves ML endpoints automatically.

---

## 4. Interactive Simulation Workspace Dashboard
Open [http://localhost:8081/index.html](http://localhost:8081/index.html) in any modern browser to access the control panel:
1. **Interactive Simulator**: Drag sliders to customize a mock borrower profile. It calculates score ranges and displays decision metrics (`LOW`, `MEDIUM`, `HIGH`) instantly using real-time SVG charts.
2. **Matrix Engine**: Customize feature weights (Annual Income, Debt-To-Income, Credit Vintage, Delinquency record) and low/medium risk classification thresholds. Saves configuration updates into the MySQL database tables.
3. **Audit History Portal**: View version histories, log dates, active indicator badges, and perform instant database score configuration rollbacks.

---

## 5. API Reference & Usage

### 1. Calculate Unified Score
- **URL**: `/lms/v2/risk/score`
- **Method**: `POST`
- **Payload**:
  ```json
  {
    "annualIncome": 75000.0,
    "debtToIncome": 0.25,
    "creditMonths": 36,
    "numDelinquencies24m": 0,
    "employmentYears": 4.5
  }
  ```
- **Response**:
  ```json
  {
    "riskProbability": 0.22,
    "riskScore0To100": 22.0,
    "features": { ... },
    "scoringMode": "FORMULA",
    "formulaBreakdown": { ... }
  }
  ```

### 2. Save Bureau History
- **URL**: `/lms/v2/risk/bureau-snapshot`
- **Method**: `POST`
- **Payload**:
  ```json
  {
    "customerId": "C002",
    "bureauSource": "EXPERIAN",
    "creditMonths": 24,
    "numDelinquencies24m": 1,
    "totalMonthlyObligations": 800.0,
    "rawReference": "snap-987"
  }
  ```

### 3. Create Dynamic Scorecard Matrix
- **URL**: `/lms/v2/risk/matrix`
- **Method**: `POST`
- **Payload**:
  ```json
  {
    "cibilWeight": 0.20,
    "incomeWeight": 0.20,
    "employmentWeight": 0.20,
    "dtiWeight": 0.20,
    "creditMonthsWeight": 0.20,
    "lowRiskThreshold": 30.0,
    "mediumRiskThreshold": 70.0,
    "bands": [
      {
        "featureName": "annualIncome",
        "minValue": 0.0,
        "maxValue": 99999999.0,
        "riskPoints": 40.0
      }
    ]
  }
  ```
