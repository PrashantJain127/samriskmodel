CREATE TABLE scoring_matrix (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    version INT NOT NULL,
    cibil_weight DOUBLE NOT NULL,
    income_weight DOUBLE NOT NULL,
    employment_weight DOUBLE NOT NULL,
    dti_weight DOUBLE NOT NULL,
    credit_months_weight DOUBLE NOT NULL,
    low_risk_threshold DOUBLE NOT NULL,
    medium_risk_threshold DOUBLE NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE scoring_matrix_band (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    matrix_id BIGINT NOT NULL,
    feature_name VARCHAR(50) NOT NULL,
    min_value DOUBLE NOT NULL,
    max_value DOUBLE NOT NULL,
    risk_points DOUBLE NOT NULL,
    FOREIGN KEY (matrix_id) REFERENCES scoring_matrix(id) ON DELETE CASCADE
);

-- Insert initial version 1 matrix configuration (aligning with default parameters)
INSERT INTO scoring_matrix (version, cibil_weight, income_weight, employment_weight, dti_weight, credit_months_weight, low_risk_threshold, medium_risk_threshold, is_active)
VALUES (1, 0.25, 0.20, 0.15, 0.25, 0.15, 30.0, 70.0, TRUE);

-- Insert bands for Version 1
-- annualIncome (Default: weight 0.20)
INSERT INTO scoring_matrix_band (matrix_id, feature_name, min_value, max_value, risk_points) VALUES
(1, 'annualIncome', 0.0, 25000.0, 80.0),
(1, 'annualIncome', 25000.01, 50000.0, 50.0),
(1, 'annualIncome', 50000.01, 100000.0, 30.0),
(1, 'annualIncome', 100000.01, 999999999.0, 10.0);

-- debtToIncome (Default: weight 0.25)
INSERT INTO scoring_matrix_band (matrix_id, feature_name, min_value, max_value, risk_points) VALUES
(1, 'debtToIncome', 0.0, 0.20, 10.0),
(1, 'debtToIncome', 0.2001, 0.40, 35.0),
(1, 'debtToIncome', 0.4001, 0.60, 60.0),
(1, 'debtToIncome', 0.6001, 999.0, 90.0);

-- creditMonths (Default: weight 0.15)
INSERT INTO scoring_matrix_band (matrix_id, feature_name, min_value, max_value, risk_points) VALUES
(1, 'creditMonths', 0.0, 12.0, 80.0),
(1, 'creditMonths', 12.01, 36.0, 50.0),
(1, 'creditMonths', 36.01, 72.0, 30.0),
(1, 'creditMonths', 72.01, 9999.0, 10.0);

-- numDelinquencies24m (Default: weight 0.25)
INSERT INTO scoring_matrix_band (matrix_id, feature_name, min_value, max_value, risk_points) VALUES
(1, 'numDelinquencies24m', 0.0, 0.0, 10.0),
(1, 'numDelinquencies24m', 1.0, 1.0, 40.0),
(1, 'numDelinquencies24m', 2.0, 3.0, 70.0),
(1, 'numDelinquencies24m', 4.0, 999.0, 100.0);

-- employmentYears (Default: weight 0.15)
INSERT INTO scoring_matrix_band (matrix_id, feature_name, min_value, max_value, risk_points) VALUES
(1, 'employmentYears', 0.0, 1.0, 80.0),
(1, 'employmentYears', 1.01, 3.0, 50.0),
(1, 'employmentYears', 3.01, 6.0, 25.0),
(1, 'employmentYears', 6.01, 999.0, 10.0);
