# Technical Interview & Architectural Q&A Notes

This document details key architectural decisions, engineering tradeoffs, security mitigations, and potential interviewer questions regarding the **SamRisk** platform. It acts as a comprehensive prep guide for technical reviews and presentations.

---

## 1. Key Design Decisions & Technical Tradeoffs

### Decision 1: Machine Learning Sidecar Pattern over JVM Model Execution
- **Why**: Training and executing ML models is significantly more optimized in Python due to ecosystems like Scikit-Learn, Pandas, and NumPy. Running prediction models in Java (e.g., via PMML or ONNX) often introduces library compatibility conflicts and slows down engineering velocity.
- **Tradeoff**: Calls from Java to Python introduce network hops over loopback (latency increases from <1ms to ~2-5ms). We mitigated this by setting strict **3000ms connection & read timeouts** and adding connection monitors on `/health` checks.

### Decision 2: Math Scorecard (FORMULA) as a Resilient Fallback
- **Why**: Network failures or sidecar process crashes should never block active retail banking systems from making decisions. If Python sidecars go offline, the platform degrades gracefully to pure dynamic database-driven Math Scorecards.
- **Tradeoff**: Formula calculations do not capture complex non-linear feature relationships like ML Gradient Boosting. However, it preserves uptime and ensures auto-underwriting defaults safely.

### Decision 3: dynamic persistent Matrix Configuration instead of Statically compiled parameters
- **Why**: Business rules, risk parameters, and weight metrics change based on economic cycles. Storing parameter configurations in MySQL database versions (with rollback logs) lets risk analysts modify scoring behaviors on-the-fly without recompiling Java artifacts.
- **Tradeoff**: Relies heavily on database availability. We mitigated this by validating weight sums (exactly 100%) and ranges before transaction commits.

---

## 2. Advanced Security & Scalability Considerations

### SQL Injection Prevention
- **Hazard**: The fallback module `JdbcCustomerIncomeLookup.java` performs dynamic SQL string concatenations to retrieve income columns from host application tables.
- **Mitigation**: Implemented strict regex whitelisting (`^[a-zA-Z0-9_]+$`) protecting table and column identifiers. Any suspicious input triggers validation failures, preventing malicious concatenation vectors.

### Extreme Throughput Scalability
- **Design Pattern**: Credit profiles and bureau snapshots do not change frequently during underwriting lifecycle windows (typically 30 days). In ultra-high-throughput environments, a distributed Redis caching layer should be introduced:
  - Cache results under key `risk:score:{customerId}` with a TTL of 30 days.
  - Automatically invalidate cache entries when new profile updates (`PUT /customer-profile`) or new bureau snapshots (`POST /bureau-snapshot`) are logged.

---

## 3. Common Interviewer Questions & Answers

### Q: "How does the autoconfiguration starter boot automatically inside another Spring Boot application?"
> **A**: SamRisk leverages standard Spring Boot **AutoConfiguration**. We mapped the target packages inside `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` in the `samrisk-starter` module. When this JAR is loaded on the classpath of the host application, Spring automatically scans our entities, JPA repositories, rest controllers, and services.

### Q: "Why did you build custom whitelisting validation for fallback database lookups instead of standard PreparedStatement parameterized bindings?"
> **A**: While `PreparedStatement` binds parameter values (like `?`), SQL syntax restricts parameterizing metadata elements (such as dynamic table names or column names). Since the database schema layout is configured via property strings to match the host LMS table setup, we concatenated them but built a strict regex validation barrier to ensure only clean alphanumeric configurations are processed.

### Q: "How is the Python Sidecar startup resilient if the model file is not trained yet?"
> **A**: We wrapped the loading mechanism in `api_server.py`. If `_load_pipeline` discovers that `risk_pipeline.joblib` is missing, it dynamically spawns a training execution (`train.py`) to rebuild model artifacts from CSV samples before starting the Flask thread, guaranteeing "zero-friction" local setups.
