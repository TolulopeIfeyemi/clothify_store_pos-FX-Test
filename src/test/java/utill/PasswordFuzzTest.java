package utill;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Week 8 Fuzzing — applied to PasswordUtil.matches()
 *
 * FUZZING STRATEGY (Learned and adopted from lecture Week 8):
 *   - Very long strings
 *   - Completely blank strings
 *   - Null characters embedded in strings
 *   - Newline / carriage return characters
 *   - Semicolons (SQL injection style)
 *   - Format string values (%n, %s)
 *   - Maximum / minimum integer representations as strings
 *   - BCrypt-like but corrupted strings (bit-flip mutation)
 *
 * TARGET (Fuzzing Phase 1 — Identify target,):
 *   PasswordUtil.matches(rawPassword, storedPassword)
 *
 * ORACLE (Fuzzing Phase 5 — Monitor for exceptions):
 *   matches() must NEVER throw an uncaught exception.
 *   It must always return true or false.
 *   Returning true for a fuzz input would be a CRITICAL vulnerability.
 *
 * EXPLOITABILITY ANALYSIS):
 *   If matches() returns true for a fuzz input, an attacker can bypass
 *   authentication — exploitable. If it throws, it crashes the login UI.
 */
class PasswordFuzzTest {

    // ------------------------------------------------------------------
    // FUZZ INPUT CORPUS  (Week 8 — fuzzing input types)
    // ------------------------------------------------------------------
    static List<String> fuzzInputs() {
        return List.of(
                // Blank / empty
                "",
                "   ",
                "\t",
                "\n",
                "\r\n",

                // Very long strings (boundary value )
                "A".repeat(10_000),
                "a".repeat(256),
                "$2a$12$" + "x".repeat(1000),   // BCrypt prefix + overflow

                // Null / control characters
                "\0",
                "pass\0word",
                "\0\0\0\0\0",

                // Semicolons and SQL metacharacters (injection style)
                "' OR '1'='1",
                "'; DROP TABLE user; --",
                "admin'--",
                "\" OR \"\"=\"",

                // Format string values (%n causes printf write, %s causes read)
                "%n%n%n",
                "%s%s%s%s",
                "%d%d%d",
                "%x%x%x%x",
                "%(admin)s",

                // Integer boundary representations
                String.valueOf(Integer.MAX_VALUE),
                String.valueOf(Integer.MIN_VALUE),
                String.valueOf(Long.MAX_VALUE),
                "0",
                "-1",
                "2147483648",   // MAX_INT + 1

                // Unicode and special characters
                "\uFFFD\uFFFE\uFFFF",
                "пароль",
                "密码",
                "🔑🔓",

                // BCrypt-like strings with bit flips (mutational fuzzing)
                "$2a$12$invalidhashbutlooksreal1234567890",
                "$2b$10$abc",
                "$2y$12$" + "A".repeat(53),

                // Newlines embedded
                "admin\nroot",
                "admin\r\nroot",

                // Very short
                "a",
                "1"
        );
    }

    // ------------------------------------------------------------------
    // TF-01  Fuzz stored-password slot — must never throw, never return true
    // (Fuzzing Phase 5: Monitor for exceptions/crashes)
    // ------------------------------------------------------------------
    @Test
    void fuzzStoredPassword_neverThrowsNeverAuthenticates() {
        int bypassCount = 0;
        int crashCount  = 0;

        for (String fuzzInput : fuzzInputs()) {
            String preview = fuzzInput.substring(0, Math.min(30, fuzzInput.length()));
            try {
                boolean result = PasswordUtil.matches("legitPassword", fuzzInput);
                if (result) {
                    bypassCount++;
                    System.err.println("SECURITY: matches() returned true for fuzz stored input: [" + preview + "]");
                }
            } catch (Exception e) {
                crashCount++;
                System.err.println("CRASH for fuzz stored input [" + preview + "]: " + e);
            }
        }

        assertEquals(0, crashCount,
                crashCount + " fuzz stored-password inputs caused exceptions");
        assertEquals(0, bypassCount,
                "SECURITY: " + bypassCount + " fuzz stored-password inputs authenticated — auth bypass");
    }

    // ------------------------------------------------------------------
    // TF-02  Fuzz raw-password slot — must never throw
    // If it returns true, that is a CRITICAL bypass (exploitable)
    // ------------------------------------------------------------------
    @Test
    void fuzzRawPassword_neverThrows() {
        String storedHash = PasswordUtil.hash("correctPassword");
        int bypassCount = 0;
        int crashCount  = 0;

        for (String fuzzInput : fuzzInputs()) {
            String preview = fuzzInput.substring(0, Math.min(30, fuzzInput.length()));
            try {
                boolean result = PasswordUtil.matches(fuzzInput, storedHash);
                if (result) {
                    bypassCount++;
                    System.err.println("SECURITY: fuzz raw-password authenticated: [" + preview + "]");
                }
            } catch (Exception e) {
                crashCount++;
                System.err.println("CRASH for fuzz raw input [" + preview + "]: " + e);
            }
        }

        assertEquals(0, crashCount,
                crashCount + " fuzz raw-password inputs caused exceptions");
        assertEquals(0, bypassCount,
                "CRITICAL: " + bypassCount + " fuzz raw-password inputs authenticated — BCrypt bypass");
    }

    // ------------------------------------------------------------------
    // TF-03  SQL Injection — parameterized BCrypt is not a SQL layer,
    //        but documenting that SQL metacharacters don't bypass it
    // (Penetration test approach — Week 8)
    // ------------------------------------------------------------------
    @Test
    void sqlInjectionAttemptDoesNotAuthenticate() {
        String storedHash = PasswordUtil.hash("admin123");

        String[] sqlAttacks = {
                "' OR '1'='1",
                "'; DROP TABLE user; --",
                "admin'--",
                "\" OR 1=1 --",
                "' OR 1=1 #"
        };

        for (String attack : sqlAttacks) {
            assertFalse(PasswordUtil.matches(attack, storedHash),
                    "SQL injection input must not authenticate: " + attack);
        }
    }

    // ------------------------------------------------------------------
    // TF-04  Very long password — should not cause OOM / hang
    //        (Boundary value : "very large arrays and strings")
    // ------------------------------------------------------------------
    @Test
    void veryLongPasswordDoesNotCauseOom() {
        String veryLong = "P@ss".repeat(5_000); // 20,000 chars
        String hash = PasswordUtil.hash("short");

        // Must complete in finite time and return false
        assertDoesNotThrow(() -> {
            boolean result = PasswordUtil.matches(veryLong, hash);
            assertFalse(result);
        });
    }

    // ------------------------------------------------------------------
    // TF-05  Mutational fuzzing — start from valid seed, bit-flip each char
    //        Implements AFL-style mutation strategy (Week 8)
    //        Fitness: does any mutation authenticate? (should be: none)
    // ------------------------------------------------------------------
    @Test
    void mutationalFuzzing_validSeedMutations_neverAuthenticate() {
        String seed = "admin123";
        String validHash = PasswordUtil.hash(seed);
        int crashCount = 0;
        int authBypassCount = 0;

        for (int i = 0; i < seed.length(); i++) {
            // Bit-flip: increment char by 1 (AFL walking byte flip)
            char[] mutated = seed.toCharArray();
            mutated[i] = (char)(mutated[i] + 1);
            String mutatedPassword = new String(mutated);

            try {
                boolean auth = PasswordUtil.matches(mutatedPassword, validHash);
                if (auth) authBypassCount++;
            } catch (Exception e) {
                crashCount++;
            }
        }

        assertEquals(0, crashCount,
                "Mutated inputs caused " + crashCount + " exceptions — crash-inducing inputs found");
        assertEquals(0, authBypassCount,
                "CRITICAL: " + authBypassCount + " mutated inputs authenticated — BCrypt collision or bypass");
    }

    // ------------------------------------------------------------------
    // TF-06  Default credentials check — documents the hardcoded default
    //        (Penetration test finding — AppConfig.DEFAULT_ADMIN_PASSWORD)
    //        This is a grey-box pentest: we have the source code.
    // ------------------------------------------------------------------
    @Test
    void defaultAdminPasswordIsHashedCorrectly() {
        // The default admin password is "admin123" (AppConfig line 13)
        // It is stored as a BCrypt hash via StartupDataInitializer
        String defaultRaw = "admin123";
        String hash = PasswordUtil.hash(defaultRaw);

        // Verify it round-trips
        assertTrue(PasswordUtil.matches(defaultRaw, hash),
                "Default admin password must hash and verify correctly");

        // Also verify the plaintext backdoor: if the DB stores "admin123" as plaintext
        // (legacy row), it still passes due to Branch 2 in matches()
        assertTrue(PasswordUtil.matches(defaultRaw, defaultRaw),
                "SECURITY FINDING: plaintext 'admin123' stored in DB will authenticate " +
                "without BCrypt — default credential vulnerability confirmed");
    }
}
