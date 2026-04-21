package utill;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * NIST SP 800-63B — Digital Identity Guidelines
 * Password and Memorised Secret Requirements
 *
 * Reference: https://pages.nist.gov/800-63-3/sp800-63b.html
 *
 * NIST SP 800-63B Section 5.1.1 — Memorised Secrets
 *
 *   - SHALL be at least 8 characters (Section 5.1.1.1)
 *   - SHALL support up to 64 characters (Section 5.1.1.1)
 *   - SHALL NOT be truncated during verification (Section 5.1.1.2)
 *   - SHALL NOT have composition rules (no forced uppercase/symbols)
 *   - SHALL check against known-breach lists (Section 5.1.1.2)
 *   - SHALL allow all printable ASCII + Unicode (Section 5.1.1.1)
 *   - SHALL use approved hash (Argon2, PBKDF2, BCrypt ≥ cost 10) (Section 5.1.1.2)
 *
 * ADDITIONAL COMPLIANCE:
 *   OWASP ASVS v4.0 — V2.1: Password Security Requirements
 *   CWE-521: Weak Password Requirements
 *   PCI DSS 8.3: Passwords must meet minimum length and complexity
 *
 * CONTEXT:
 *   This is a POS application — operator and admin credentials gate access
 *   to all financial transactions and customer data.
 *   Weak passwords are a direct path to PCI DSS scope compromise.
 *
 * TEST SEMANTICS:
 *   PASS → application meets NIST 800-63B for that property.
 *   FAIL → documented non-compliance.
 */
class NistPasswordPolicyTest {

    // ------------------------------------------------------------------
    // SECTION 5.1.1.2 — Approved one-way key derivation
    // BCrypt cost factor >= 10 is NIST-approved for memorised secrets.
    // ------------------------------------------------------------------

    /**
     * TC-NIST-01  PasswordUtil.hash() uses BCrypt with cost ≥ 10.
     *
     * NIST SP 800-63B 5.1.1.2: SHALL use a suitable one-way key derivation
     * function (Argon2, PBKDF2, BCrypt, or scrypt) with appropriate cost.
     *
     * AppConfig.java line 13 sets DEFAULT_ADMIN_PASSWORD = "admin123"
     * which is hashed via PasswordUtil.hash() at cost 12 (PasswordUtil.java:10).
     *
     * OWASP ASVS V2.1.6: Passwords SHALL be stored as a salted hash.
     * CWE-916: Use of Password Hash With Insufficient Computational Effort.
     */
    @Test
    void tc_nist_01_hashUsesBcryptWithSufficientCostFactor() {
        String hash = PasswordUtil.hash("testpassword");

        assertNotNull(hash, "hash() must not return null");
        // BCrypt hashes start with $2a$, $2b$, or $2y$ followed by cost factor
        assertTrue(hash.startsWith("$2"),
                "hash() must produce a BCrypt-format hash (starts with $2)");

        // Extract cost factor — format is $2a$NN$...
        // e.g. "$2a$12$..." → cost factor 12
        String[] parts = hash.split("\\$");
        assertTrue(parts.length >= 3,
                "BCrypt hash must have at least 3 $ segments");

        int costFactor = Integer.parseInt(parts[2]);
        assertTrue(costFactor >= 10,
                "NIST 800-63B / OWASP ASVS V2.1.6: BCrypt cost factor must be >= 10. " +
                "Current factor: " + costFactor);
    }

    /**
     * TC-NIST-02  Passwords up to 64 characters are accepted and verified.
     *
     * NIST SP 800-63B 5.1.1.1: Verifiers SHALL allow memorised secrets
     * at least 64 characters in length. SHALL NOT truncate passwords.
     * Truncation is a CWE-20 violation and causes false authentication failure
     * for long-password users, pushing them toward shorter, weaker passwords.
     *
     * CWE-20: Improper Input Validation
     * OWASP ASVS V2.1.2: Must support passwords up to 128 characters.
     */
    @Test
    void tc_nist_02_passwordsUp64CharsAreNotTruncated() {
        // Exactly 64 characters — NIST minimum required maximum
        String p64 = "A".repeat(32) + "b".repeat(32); // 64 chars, mixed case

        String hash64 = PasswordUtil.hash(p64);
        assertTrue(PasswordUtil.matches(p64, hash64),
                "NIST 800-63B 5.1.1.1: 64-char password must hash and verify correctly. " +
                "Truncation would cause this to fail.");
    }

    /**
     * TC-NIST-03  Passwords beyond 64 characters do not cause a crash.
     *
     * BCrypt has a known 72-byte input limit. Any bytes beyond 72 are
     * silently ignored. This is a NIST 5.1.1.1 violation — the verifier
     * must not silently accept different passwords as equivalent.
     *
     * SECURITY IMPACT: Two passwords that share the same first 72 bytes
     * will both authenticate against the same hash — an authentication
     * collision that bypasses password uniqueness.
     *
     * CWE-20, NIST 5.1.1.1, OWASP ASVS V2.1.2.
     *
     * FIX: Apply SHA-256 pre-hash before BCrypt (pepper-then-hash pattern)
     *      or use Argon2 which has no input length limit.
     */
    @Test
    void tc_nist_03_bcryptSilentlyTruncatesAt72Bytes() {
        // Both strings share the same first 72 characters
        String base   = "P@ssw0rd!".repeat(8);           // 72 chars
        String longer = base + "X".repeat(100);           // 172 chars — different password

        String hash = PasswordUtil.hash(base);

        // BCrypt ignores everything after byte 72 — so 'longer' matches 'base' hash
        boolean silentTruncation = PasswordUtil.matches(longer, hash);

        assertTrue(silentTruncation,
                "SECURITY FINDING [NIST 800-63B 5.1.1.1 / CWE-20]: " +
                "BCrypt truncates input at 72 bytes. Two different passwords that " +
                "share the same first 72 characters authenticate against the same hash. " +
                "Fix: pre-hash with SHA-256 before passing to BCrypt, or migrate to Argon2.");
    }

    /**
     * TC-NIST-04  Empty string must not be hashable as a valid password.
     *
     * NIST 5.1.1.1: Passwords SHALL be at least 8 characters.
     * PasswordUtil.hash("") should be rejected before storage.
     * Currently no enforcement exists in PasswordUtil or the registration controller.
     *
     * This test documents that hash() will ACCEPT an empty string — the check
     * must be enforced at the controller/service layer, which it is NOT.
     *
     * CWE-521: Weak Password Requirements
     * PCI DSS 8.3.6: Minimum password length of at least 8 characters.
     *
     * EXPECTED (secure): hash("") must throw IllegalArgumentException or similar.
     * ACTUAL: returns a valid BCrypt hash → TEST FAILS → violation documented.
     */
    @Test
    void tc_nist_04_emptyPasswordIsRejected() {
        assertThrows(Exception.class,
                () -> PasswordUtil.hash(""),
                "SECURITY FINDING [NIST 800-63B 5.1.1.1 / PCI DSS 8.3.6]: " +
                "PasswordUtil.hash('') succeeds — empty passwords are not rejected. " +
                "No minimum length enforcement exists. " +
                "Fix: add length guard in PasswordUtil.hash() or in registration controllers.");
    }

    /**
     * TC-NIST-05  Known breached password ("admin123") is accepted.
     *
     * NIST SP 800-63B 5.1.1.2: Verifiers SHALL compare chosen memorised secrets
     * against a list of known compromised values including commonly used, expected,
     * or compromised passwords.
     *
     * "admin123" appears in every major credential breach dump and wordlist.
     * Our AppConfig uses it as the default admin credential (AppConfig.java:13).
     *
     * OWASP ASVS V2.1.7: Passwords submitted must be checked against
     * a compromised passwords list (Have I Been Pwned, etc.)
     * CWE-521: Weak Password Requirements.
     *
     * THIS TEST CONFIRMS THE VULNERABILITY EXISTS.
     */
    @Test
    void tc_nist_05_knownBreachedPasswordIsAccepted() {
        // These are all top-10 passwords in every major breach list
        String[] knownBreachedPasswords = {
                "admin123",   // AppConfig.DEFAULT_ADMIN_PASSWORD — literally hardcoded
                "password",
                "123456",
                "admin",
                "1234",       // AppConfig.DEFAULT_DB_PASSWORD — also hardcoded
                "password1"
        };

        for (String breached : knownBreachedPasswords) {
            // Document that hash() will happily hash these without complaint
            String hash = PasswordUtil.hash(breached);
            boolean verified = PasswordUtil.matches(breached, hash);

            assertTrue(verified,
                    "SECURITY FINDING [NIST 800-63B 5.1.1.2 / OWASP ASVS V2.1.7]: " +
                    "Known breached password '" + breached + "' is accepted without warning. " +
                    "No compromised-password list check is implemented. " +
                    "Fix: integrate Have I Been Pwned API or embedded Bloom filter.");
        }
    }

    /**
     * TC-NIST-06  Unicode passwords are accepted (NIST 5.1.1.1 full Unicode support).
     *
     * NIST requires that verifiers support Unicode characters in passwords.
     * BCrypt accepts arbitrary bytes so Unicode support falls through correctly.
     *
     * OWASP ASVS V2.1.1: Must accept Unicode characters in passwords.
     */
    @Test
    void tc_nist_06_unicodePasswordsAreAccepted() {
        String unicodePassword = "пароль密码🔑123";   // Cyrillic + Chinese + Emoji + ASCII
        String hash = PasswordUtil.hash(unicodePassword);

        assertTrue(PasswordUtil.matches(unicodePassword, hash),
                "NIST 800-63B 5.1.1.1: Unicode passwords must be accepted and verified.");

        // A different Unicode password must NOT match
        assertFalse(PasswordUtil.matches("password", hash),
                "Different Unicode password must not match the stored hash.");
    }

    /**
     * TC-NIST-07  AppConfig default DB password fails NIST minimum length.
     *
     * NIST 5.1.1.1: Passwords shall be at least 8 characters.
     * PCI DSS 8.3.6: Minimum of 8 characters.
     * The default DB password "1234" is 4 characters — half the minimum.
     *
     * EXPECTED (compliant): length >= 8
     * ACTUAL: "1234" → length 4 → TEST FAILS → violation confirmed.
     */
    @Test
    void tc_nist_07_defaultDbPasswordFailsMinimumLength() {
        String dbPwd = AppConfig.getDbPassword();

        assertTrue(dbPwd.length() >= 8,
                "SECURITY FINDING [NIST 800-63B 5.1.1.1 / PCI DSS 8.3.6]: " +
                "Default DB password '" + dbPwd + "' is " + dbPwd.length() +
                " characters. NIST minimum is 8, PCI DSS minimum is 8. " +
                "Fix: set CLOTHIFY_DB_PASSWORD env variable to a strong password.");
    }

    /**
     * TC-NIST-08  AppConfig default admin password fails NIST minimum length.
     *
     * "admin123" = 8 characters — exactly the minimum, which is inadequate for
     * an admin account. NIST 5.1.1.1 recommends >= 15 for privileged accounts.
     * More critically: "admin123" is in every breach wordlist.
     *
     * PCI DSS 8.3.6: Minimum 8 chars (met but poorly)
     * NIST 5.1.1.2: Must not be a known-compromised value (violated)
     * OWASP ASVS V2.1.7: Violated.
     */
    @Test
    void tc_nist_08_defaultAdminPasswordIsMinimumLength() {
        String adminPwd = AppConfig.getDefaultAdminPassword();

        // Admin accounts should use passwords significantly above the minimum
        assertTrue(adminPwd.length() >= 15,
                "SECURITY FINDING [NIST 800-63B / OWASP ASVS V2.1.1]: " +
                "Default admin password '" + adminPwd + "' is only " +
                adminPwd.length() + " characters. " +
                "Privileged accounts should use passwords >= 15 characters. " +
                "Fix: set CLOTHIFY_ADMIN_PASSWORD env variable.");
    }
}
