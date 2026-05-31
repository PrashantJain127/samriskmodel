# SamRisk Enterprise Platform

[![Java CI](https://img.shields.io/badge/Java-21-blue.svg)](https://jdk.java.net/21/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Python ML](https://img.shields.io/badge/Python-3.12-blue.svg)](https://www.python.org/)
[![License](https://img.shields.io/badge/License-Apache_2.0-lightgrey.svg)](LICENSE)

SamRisk is a high-performance, enterprise-grade **dual-engine credit risk scoring platform** designed to calculate customer default probabilities. It integrates a local dynamic database-driven Math Scorecard with a containerized Python Scikit-Learn Gradient Boosting Machine learning sidecar.

---

## Key Features
- 🚀 **Dual-Engine Scoring Architecture**: Choose between Math Scorecard (`FORMULA`), ML Model (`ML`), or weighted average blends (`HYBRID`).
- 🛠️ **Dynamic Matrix Management**: Store, version, audit, and roll back scoring matrices dynamically from a MySQL database on-the-fly without rebuilding Java binaries.
- 🛡️ **Advanced Security Shield**: Built-in regex Whitelist sanitizers protecting fallback JDBC connectors from SQL injection.
- 🩹 **Self-Healing Sidecar Startup**: Auto-detects missing machine learning model artifacts on Flask startup and triggers pipeline training automatically.
- 🖥️ **Premium Control Dashboard**: Real-time responsive HTML5 glassmorphism simulator console with custom HSL theme controls, SVG gauge charts, and liveness connection pulsing lights.
- 🧪 **Complete Test Coverage**: Automated test suites covering validations, scorecard math, matrix version operations, REST API controller MVC mock tests, and Python API runs.

---

## Architectural Breakdown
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

---

## Quick Start in 60 Seconds

### Running with Docker Compose
Spin up the entire persistent orchestration stack (database, Python microservice sidecar, dynamic model training) with a single command:
```bash
docker compose up --build -d
```

### Manual Local Execution
1. **Start Python Sidecar**:
   ```bash
   cd risk-scoring-sklearn
   pip install -r requirements.txt
   python -m src.train
   python -m src.api_server
   ```
2. **Start Java Spring Platform**:
   ```bash
   # Build Maven Reactor
   mvn clean install
   
   # Launch standalone service
   mvn -pl samrisk-app spring-boot:run
   ```
3. **Experience the Dashboard**: Open [http://localhost:8081/index.html](http://localhost:8081/index.html) in your browser!

---

## Module Overview

- **`samrisk-api`**: Standardized DTO request/response contract interfaces.
- **`samrisk-data`**: JPA entities, composite repositories, raw JDBC lookup tables.
- **`samrisk-service`**: Dynamic rule engines, validation constraints, sidecar bridges.
- **`samrisk-web`**: REST routing controllers and Sanitized Global Exception advice.
- **`samrisk-starter`**: Spring Autoconfigure import bindings.
- **`samrisk-app`**: Executable microservice container.

---

## Developer Documentation Directory (`docs/`)

Explore our deep-dive documentation portal for interview preparations, architecture reviews, and operational logs:

1. 🏛️ **[ARCHITECTURE.md](docs/ARCHITECTURE.md)**: Deep-dive modular designs, system responsibilities, dependency mappings, and detailed sequence flow diagrams.
2. 📖 **[USER_GUIDE.md](docs/USER_GUIDE.md)**: Configuration properties maps, local builds, Docker orchestration settings, interactive UI metrics, and REST API payload examples.
3. 🚶‍♂️ **[SYSTEM_WALKTHROUGH.md](docs/SYSTEM_WALKTHROUGH.md)**: Step-by-step code trace of dynamic feature mapping, SQL fallback engines, parameter whitelisting, scoring, and response builders.
4. 🧪 **[TESTING_GUIDE.md](docs/TESTING_GUIDE.md)**: Automated test execution layouts (Maven & unittest), coverage logs, and validation edge cases.
5. 🎓 **[INTERVIEW_NOTES.md](docs/INTERVIEW_NOTES.md)**: Real-world engineering tradeoffs, security mitigations, scalability patterns, and high-frequency interviewer Q&A.
