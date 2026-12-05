package com.ish.intake.util;

import com.ish.intake.entity.IncomeFrequency;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SsnCryptoHelperTest {

    @Test
    void normalizesMasksAndComputesDeterministicBlindIndex() {
        SsnCryptoHelper helper = new SsnCryptoHelper("TEST_ONLY_SSN_SALT_2026");

        String normalized = helper.normalizeSsn("999124455");
        assertEquals("999-12-4455", normalized);
        assertEquals("***-**-4455", helper.maskSsn(normalized));

        String hash1 = helper.computeBlindIndex("999-12-4455");
        String hash2 = helper.computeBlindIndex("999124455");
        assertEquals(64, hash1.length());
        assertEquals(hash1, hash2);
        assertNotEquals(hash1, helper.computeBlindIndex("999-12-4456"));
    }

    @Test
    void rejectsInvalidSsnAndShortSalt() {
        assertThrows(IllegalStateException.class, () -> new SsnCryptoHelper("short"));
        SsnCryptoHelper helper = new SsnCryptoHelper("TEST_ONLY_SSN_SALT_2026");
        assertThrows(IllegalArgumentException.class, () -> helper.normalizeSsn("12345"));
    }

    @Test
    void convertsIncomeFrequenciesToStandardizedMonthlyAmounts() {
        assertEquals(new BigDecimal("433.33"), IncomeFrequency.WEEKLY.toMonthlyAmount(new BigDecimal("100.00")));
        assertEquals(new BigDecimal("216.67"), IncomeFrequency.BI_WEEKLY.toMonthlyAmount(new BigDecimal("100.00")));
        assertEquals(new BigDecimal("1000.00"), IncomeFrequency.MONTHLY.toMonthlyAmount(new BigDecimal("1000.00")));
        assertEquals(new BigDecimal("1000.00"), IncomeFrequency.ANNUAL.toMonthlyAmount(new BigDecimal("12000.00")));
    }
}
