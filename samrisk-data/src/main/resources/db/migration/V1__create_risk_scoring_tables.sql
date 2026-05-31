-- SamRisk schema: cached application / AA fields and bureau pulls.

CREATE TABLE IF NOT EXISTS customer_risk_profile (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    customer_id         VARCHAR(45)     NOT NULL,
    annual_income       DECIMAL(19, 2)  NULL,
    employment_years    DECIMAL(8, 2)   NULL,
    debt_to_income      DECIMAL(8, 4)   NULL,
    income_source         VARCHAR(32)     NULL,
    created_at          TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_customer_risk_profile_customer (customer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS bureau_snapshot (
    id                          BIGINT          NOT NULL AUTO_INCREMENT,
    customer_id                 VARCHAR(45)     NOT NULL,
    bureau_source               VARCHAR(32)     NOT NULL DEFAULT 'CIBIL',
    credit_months               INT             NOT NULL,
    num_delinquencies_24m       INT             NOT NULL DEFAULT 0,
    total_monthly_obligations   DECIMAL(19, 2)  NULL,
    pulled_at                   TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    raw_reference               VARCHAR(128)    NULL,
    PRIMARY KEY (id),
    KEY idx_bureau_snapshot_customer_pulled (customer_id, pulled_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
