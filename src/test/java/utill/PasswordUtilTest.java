package utill;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Whitebox branch-coverage tests for PasswordUtil.
 *
 * PasswordUtil.matches() has four branches:
 *
 *   Branch 1 – storedPassword == null                         → return false
 *   Branch 2 – rawPassword.equals(storedPassword) == true     → return true  (legacy plain-text)
 *   Branch 3 – BCrypt.checkpw() → true or false               → propagate
 *   Branch 4 – BCrypt.checkpw() throws RuntimeException (e.g. IllegalArgumentException,
 *              StringIndexOutOfBoundsException for empty strings) → return false
 *
 * Coverage map
 * ┌──────────────────────────────────────┬───────────────────────────────────┐
 * │ Test                                 │ Branches hit                      │
 * ├──────────────────────────────────────┼───────────────────────────────────┤
 * │ TC-PW-01 hashRoundTrip               │ Branch 3 (BCrypt match = true)    │
 * │ TC-PW-02 legacyPlainTextMatch        │ Branch 2 (equals = true)          │
 * │ TC-PW-03 legacyPlainTextMismatch     │ Branch 2 false → Branch 3 false   │
 * │ TC-PW-04 nullStoredPasswordReturnsFalse │ Branch 1                       │
 * │ TC-PW-05 malformedHashReturnsFalse   │ Branch 4 (IllegalArgumentException)│
 * │ TC-PW-06 bcryptWrongPasswordFalse    │ Branch 3 (BCrypt match = false)   │
 * └──────────────────────────────────────┴───────────────────────────────────┘
 */
class PasswordUtilTest {

    // ------------------------------------------------------------------
    // TC-PW-01  hash → BCrypt round-trip (Branch 3, true path)
    // ------------------------------------------------------------------
    @Test
    void hashRoundTrip() {
        String raw = "P@ssw0rd123";
        String hashed = PasswordUtil.hash(raw);

        assertNotNull(hashed, "hash() must not return null");
        assertNotEquals(raw, hashed, "hash() must not return the plain-text value");
        assertTrue(PasswordUtil.matches(raw, hashed),
                "matches() must return true for the original password against its BCrypt hash");
    }

    // ------------------------------------------------------------------
    // TC-PW-02  Legacy plain-text equality (Branch 2, true path)
    // Target: rawPassword.equals(storedPassword) → true
    // ------------------------------------------------------------------
    @Test
    void legacyPlainTextMatch() {
        assertTrue(PasswordUtil.matches("admin123", "admin123"),
                "matches() must return true when rawPassword equals storedPassword (legacy support)");
    }

    // ------------------------------------------------------------------
    // TC-PW-03  Legacy plain-text mismatch falls through to BCrypt
    //           (Branch 2 false → Branch 3 false)
    // ------------------------------------------------------------------
    @Test
    void legacyPlainTextMismatch() {
        assertFalse(PasswordUtil.matches("admin123", "different"),
                "matches() must return false when passwords differ and storedPassword is not a BCrypt hash");
    }

    // ------------------------------------------------------------------
    // TC-PW-04  Null stored password (Branch 1)
    // Target: storedPassword == null → return false immediately
    // ------------------------------------------------------------------
    @Test
    void nullStoredPasswordReturnsFalse() {
        assertFalse(PasswordUtil.matches("anyPassword", null),
                "matches() must return false when storedPassword is null");
    }

    // ------------------------------------------------------------------
    // TC-PW-05  Malformed BCrypt string triggers IllegalArgumentException
    //           (Branch 4 – catch block)
    // Target: BCrypt.checkpw() throws → caught → return false
    // ------------------------------------------------------------------
    @Test
    void malformedHashReturnsFalse() {
        // A string that is not a valid BCrypt hash will cause BCrypt.checkpw()
        // to throw IllegalArgumentException, which the catch block must silence.
        assertFalse(PasswordUtil.matches("somePassword", "not-a-bcrypt-hash"),
                "matches() must return false for a malformed (non-BCrypt) stored password");
    }

    // ------------------------------------------------------------------
    // TC-PW-06  Correct BCrypt hash of a DIFFERENT password (Branch 3, false)
    // ------------------------------------------------------------------
    @Test
    void bcryptWrongPasswordReturnsFalse() {
        String correctHash = PasswordUtil.hash("correctPassword");
        assertFalse(PasswordUtil.matches("wrongPassword", correctHash),
                "matches() must return false when the raw password does not match the BCrypt hash");
    }

    // ------------------------------------------------------------------
    // TC-PW-07  Security: plain-text equality check is a timing-attack surface
    // This test documents the known vulnerability: if a stored password is
    // plain text (e.g., legacy DB row), matches() returns true without BCrypt.
    // A secure implementation should always use constant-time comparison.
    // ------------------------------------------------------------------
    @Test
    void securityNote_plainTextComparisonBypassesBCrypt() {
        // Demonstrates Branch 2: the plain-text shortcut fires BEFORE BCrypt.
        // Any DB row where password column == raw text will authenticate without hashing.
        String legacyPlaintext = "admin123";
        assertTrue(PasswordUtil.matches(legacyPlaintext, legacyPlaintext),
                "SECURITY NOTICE: plain-text stored passwords are accepted without BCrypt — " +
                "this is intentional legacy support but is a timing-attack risk");
    }
}
