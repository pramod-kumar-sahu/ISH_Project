package com.ish.intake.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Utility for normalizing synthetic SSNs, producing ***-**-1234 display masks,
 * and computing salted SHA-256 blind indexes for O(1) duplicate detection.
 */
@Component
public class SsnCryptoHelper {

    private final String salt;

    public SsnCryptoHelper(@Value("${ish.security.ssn-hash-salt:}") String salt) {
        if (salt == null || salt.trim().length() < 12) {
            throw new IllegalStateException(
                    "SSN blind-index salt is missing or too short. Configure ish.security.ssn-hash-salt / ISH_SSN_HASH_SALT.");
        }
        this.salt = salt.trim();
    }

    public String normalizeSsn(String rawSsn) {
        String digits = rawSsn == null ? "" : rawSsn.replaceAll("[^0-9]", "");
        if (digits.length() != 9) {
            throw new IllegalArgumentException("Synthetic SSN must contain exactly 9 digits");
        }
        return digits.substring(0, 3) + "-" + digits.substring(3, 5) + "-" + digits.substring(5);
    }

    public String maskSsn(String normalizedSsn) {
        String digits = normalizedSsn.replaceAll("[^0-9]", "");
        return "***-**-" + digits.substring(5);
    }

    public String computeBlindIndex(String normalizedSsn) {
        String digits = normalizedSsn.replaceAll("[^0-9]", "");
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((salt + ":" + digits).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
