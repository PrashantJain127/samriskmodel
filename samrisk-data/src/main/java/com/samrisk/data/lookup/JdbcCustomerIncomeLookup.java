package com.samrisk.data.lookup;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcCustomerIncomeLookup implements CustomerIncomeLookup {

    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("^[a-zA-Z0-9_]+$");

    private final JdbcTemplate jdbcTemplate;
    private final String customersTable;
    private final String customerIdColumn;
    private final String annualIncomeColumn;

    public JdbcCustomerIncomeLookup(
            JdbcTemplate jdbcTemplate,
            @Value("${samrisk.lms.customers-table:customers}") String customersTable,
            @Value("${samrisk.lms.customer-id-column:customer_id}") String customerIdColumn,
            @Value("${samrisk.lms.annual-income-column:annual_income}") String annualIncomeColumn) {
        this.jdbcTemplate = jdbcTemplate;

        // Whitelist dynamic SQL identifiers to prevent injection
        validateIdentifier(customersTable, "customers-table");
        validateIdentifier(customerIdColumn, "customer-id-column");
        validateIdentifier(annualIncomeColumn, "annual-income-column");

        this.customersTable = customersTable;
        this.customerIdColumn = customerIdColumn;
        this.annualIncomeColumn = annualIncomeColumn;
    }

    private void validateIdentifier(String val, String fieldName) {
        if (val == null || !IDENTIFIER_PATTERN.matcher(val).matches()) {
            throw new IllegalArgumentException("Invalid dynamic SQL identifier for " + fieldName + ": " + val);
        }
    }

    @Override
    public Optional<String> findAnnualIncomeRaw(String customerId) {
        String sql =
                "SELECT "
                        + annualIncomeColumn
                        + " FROM "
                        + customersTable
                        + " WHERE "
                        + customerIdColumn
                        + " = ? LIMIT 1";
        List<String> rows = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString(1), customerId);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(rows.get(0));
    }
}
