# SamRisk

Modular customer risk scoring for **SamLMS**. Runs standalone or embeds in `samlmsapi` via `samrisk-starter`.

## Modules

| Module | Role |
|--------|------|
| `samrisk-api` | DTOs / JSON contracts |
| `samrisk-data` | JPA entities, repositories, Flyway `V1` schema |
| `samrisk-service` | Feature mapper, bureau/profile storage, ML HTTP bridge |
| `samrisk-web` | REST API |
| `samrisk-starter` | Spring Boot auto-configuration for SamLMS |
| `samrisk-app` | Standalone service (port 8081) |
| `risk-scoring-sklearn` | Python ML sidecar (port 8765) |

## Quick start (embedded in SamLMS)

```bash
# 1. Build everything (from SamLMS reactor)
cd ../SamLMS
mvn clean install -DskipTests

# 2. DB: apply V1 migration once (if tables missing)
#    samrisk-data/src/main/resources/db/migration/V1__create_risk_scoring_tables.sql

# 3. ML sidecar
cd ../samrisk
docker compose up -d risk-scoring

# 4. Enable scoring in SamLMS samlmsapi/src/main/resources/application.properties
#    samrisk.scoring.enabled=true

# 5. Run samlmsapi, then use Postman or curl below
```

## Postman

Import into Postman:

- Collection: [`docs/SamRisk.postman_collection.json`](docs/SamRisk.postman_collection.json)
- Environment: [`docs/SamRisk-LMS.postman_environment.json`](docs/SamRisk-LMS.postman_environment.json)

Run requests **1 → 2 → 3 → 4** in order for the embedded LMS folder.

## Configurable risk formula (financial inclusion scorecard)

Scoring mode is set with `samrisk.scoring.mode`:

| Mode | Description |
|------|-------------|
| `FORMULA` | Matrix bands + weights in YAML (no Python required) |
| `ML` | scikit-learn sidecar only |
| `HYBRID` | Weighted blend (`samrisk.scoring.hybrid.ml-weight` / `formula-weight`) |

Each parameter uses **bands**: if `value <= max-value` → assign `risk-points` (0–100, higher = riskier).  
Final score = weighted average of band points (weights normalized to sum to 1).

**View active matrix:** `GET /lms/v2/risk/config/formula`

**Example override** (`application.yml` or `application.properties`):

```yaml
samrisk:
  scoring:
    mode: FORMULA
  formula:
    parameters:
      - feature: numDelinquencies24m
        weight: 0.30
        bands:
          - { max-value: 0, risk-points: 5 }
          - { max-value: 999999, risk-points: 90 }
```

Default matrix ships in `samrisk-service/src/main/resources/application-samrisk-default.yml`  
(imported via `spring.config.import=optional:classpath:application-samrisk-default.yml`).

## API reference (SamLMS embedded)

Base URL: `http://localhost:8080` (default Spring Boot port)  
Base path: `/lms/v2/risk`

| Method | Path | Description |
|--------|------|-------------|
| `PUT` | `/customer-profile` | Upsert application/AA income & employment |
| `POST` | `/bureau-snapshot` | Store latest CIBIL-style pull |
| `GET` | `/features/customer/{customerId}` | Map stored data → ML features (no score) |
| `POST` | `/score/customer/{customerId}` | Map + call sklearn → probability & 0–100 score |
| `POST` | `/score` | Score from raw feature JSON (bypasses DB) |

### Example: full customer flow (curl)

```bash
BASE=http://localhost:8080/lms/v2/risk
CID=C001

curl -s -X PUT "$BASE/customer-profile" -H "Content-Type: application/json" -d "{
  \"customerId\": \"$CID\",
  \"annualIncome\": 42000,
  \"employmentYears\": 1.5,
  \"incomeSource\": \"APPLICATION\"
}"

curl -s -X POST "$BASE/bureau-snapshot" -H "Content-Type: application/json" -d "{
  \"customerId\": \"$CID\",
  \"bureauSource\": \"CIBIL\",
  \"creditMonths\": 18,
  \"numDelinquencies24m\": 2,
  \"totalMonthlyObligations\": 1470
}"

curl -s "$BASE/features/customer/$CID"

curl -s -X POST "$BASE/score/customer/$CID"
```

**DTI note:** If `debtToIncome` is omitted on the profile, it is computed as  
`totalMonthlyObligations / (annualIncome / 12)` from the latest bureau snapshot.

### Direct score (no DB)

```bash
curl -s -X POST http://localhost:8080/lms/v2/risk/score \
  -H "Content-Type: application/json" \
  -d '{
    "annualIncome": 42000,
    "debtToIncome": 0.42,
    "creditMonths": 18,
    "numDelinquencies24m": 2,
    "employmentYears": 1.5
  }'
```

Example response:

```json
{
  "riskProbability": 0.82,
  "riskScore0To100": 82.0,
  "features": { ... }
}
```

### HTTP status codes

| Code | Meaning |
|------|---------|
| `200` | Success |
| `201` | Bureau snapshot created |
| `422` | Missing profile/bureau fields (`RiskFeatureIncompleteException`) |
| `502` | ML service error or unreachable |
| `503` | `samrisk.scoring.enabled=false` |

## Configuration (SamLMS)

`samlmsapi/src/main/resources/application.properties`:

```properties
samrisk.enabled=true
samrisk.scoring.enabled=true
samrisk.scoring.base-url=http://127.0.0.1:8765
samrisk.api.base-path=/lms/v2/risk

# Legacy (still supported):
risk.scoring.enabled=true
risk.scoring.base-url=http://127.0.0.1:8765
```

Optional LMS income fallback (reads `customers.annual_income`):

```properties
samrisk.lms.customers-table=customers
samrisk.lms.customer-id-column=customer_id
samrisk.lms.annual-income-column=annual_income
```

## Standalone `samrisk-app`

```bash
docker compose up -d risk-scoring
mvn -pl samrisk-app spring-boot:run
```

API base: `http://localhost:8081/api/v1/risk` (see `samrisk-app/src/main/resources/application.yml`).

Flyway runs automatically on startup against the configured datasource.

## Build only SamRisk

```bash
cd samrisk
mvn clean install
```

## Database

Tables: `customer_risk_profile`, `bureau_snapshot`  
Script: `samrisk-data/src/main/resources/db/migration/V1__create_risk_scoring_tables.sql`

## ML sidecar only

```bash
cd risk-scoring-sklearn
pip install -r requirements.txt
python -m src.train
python -m src.api_server
# POST http://localhost:8765/v1/score
```
