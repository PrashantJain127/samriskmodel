package com.samrisk.data.lookup;

import java.util.Optional;

/**
 * Optional fallback to read declared income from the host LMS {@code customers} table.
 */
public interface CustomerIncomeLookup {

    Optional<String> findAnnualIncomeRaw(String customerId);
}
