package utill;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test #3 — Fuzzing the email validator (JQF target).
 *
 * WHY THIS CLASS EXISTS
 * ─────────────────────
 * UserRegistrationFormController previously embedded the validation regex
 * inline, making it impossible to fuzz without a JavaFX runtime.
 * EmailValidator was extracted specifically to enable this test.
 *
 * JQF INTEGRATION
 * ───────────────
 * JQF (JVM QuickCheck with Fuzz) wraps @Test methods and drives them with
 * corpus-guided fuzzing.  To run with JQF:
 *
 *   mvn jqf:fuzz -Dclass=utill.EmailValidatorFuzzTest -Dmethod=fuzzNeverThrows
 *
 * The dependency to add to pom.xml:
 *   <dependency>
 *     <groupId>edu.berkeley.cs.jqf</groupId>
 *     <artifactId>jqf-fuzz</artifactId>
 *     <version>2.0</version>
 *     <scope>test</scope>
 *   </dependency>
 *
 * ORACLE
 * ──────
 *  1. isValid() must NEVER throw — for any string input.
 *  2. isValid() must return false for null input.
 *  3. isValid() must return false for blank input.
 *  4. Any string accepted by isValid() must contain exactly one '@'.
 *  5. Unicode / multi-byte chars must not bypass the ASCII-only regex.
 *
 * KNOWN FINDING
 * ─────────────
 * The regex  ^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$  uses Java's default
 * Pattern.matches() which operates on Unicode code-points.  A fuzzer can
 * construct inputs using lookalike Unicode characters (e.g. U+FF20 ＠ —
 * fullwidth @) that visually resemble a valid email but are rejected, or
 * inputs using ASCII-range chars that pass despite being invalid per
 * RFC 5321.  FT-EMAIL-05 demonstrates the fullwidth-@ edge case.
 */
class EmailValidatorFuzzTest {

    // ── Hand-crafted fuzz corpus ──────────────────────────────────────────

    private static final List<String> SHOULD_ACCEPT = List.of(
            "user@example.com",
            "user.name+tag@sub.domain.org",
            "a@b.io",
            "U_S.E-R@my-host.co.uk"
    );

    // Arrays.asList() is used instead of List.of() because List.of() rejects
    // null elements with NullPointerException at class-init time — which would
    // crash the entire test class before any test runs. null is a valid fuzz
    // input (it tests the null-guard in EmailValidator.isValid()).
    private static final List<String> SHOULD_REJECT = Arrays.asList(
            // Null / blank
            null,
            "",
            "   ",
            "\t",
            "\n",

            // Missing @
            "notanemail",
            "missingatsign.com",

            // Multiple @
            "a@@b.com",
            "user@@domain.com",

            // Unicode lookalikes (fullwidth @ U+FF20)
            "user\uFF20domain.com",

            // Unicode in local part
            "пользователь@example.com",
            "用户@域名.com",

            // Emoji
            "user\uD83D\uDD11@example.com",

            // Very long with embedded space — space is not in the allowed charset
            // so these are rejected AND probe for ReDoS / overflow behaviour.
            "A".repeat(10_000) + " @example.com",
            "user@" + "x".repeat(10_000) + " .com",

            // No domain
            "user@",
            "@domain.com",

            // SQL injection in email field
            "' OR '1'='1@example.com",
            "admin'--@host.com",

            // Format strings
            "%n@example.com",
            "%s%s@x.com",

            // Null character embedded
            "user\0@example.com",

            // Newline injection (SMTP header injection vector)
            "user\n@example.com",
            "user\r\n@example.com",

            // Control characters
            // NOTE: \u0001 (SOH) is intentionally OMITTED from this list.
            // EmailValidator.isValid() calls email.trim() before matching.
            // String.trim() strips any char with code point ≤ U+0020, which
            // includes SOH (\u0001, code point 1).  So isValid("\u0001user@example.com")
            // silently returns TRUE — a security finding documented in FT-EMAIL-07.
            "user@exam\u007Fple.com"
    );

    // ── FT-EMAIL-01  All valid addresses are accepted ─────────────────────
    @Test
    void validAddressesAreAccepted() {
        for (String email : SHOULD_ACCEPT) {
            assertTrue(EmailValidator.isValid(email),
                    "Expected valid: " + email);
        }
    }

    // ── FT-EMAIL-02  All invalid / fuzz inputs are rejected ───────────────
    @Test
    void invalidAndFuzzInputsAreRejected() {
        for (String email : SHOULD_REJECT) {
            assertFalse(EmailValidator.isValid(email),
                    "Expected rejection: " + email);
        }
    }

    // ── FT-EMAIL-03  isValid() never throws for any input ─────────────────
    @Test
    void neverThrowsForAnyInput() {
        List<String> combined = new java.util.ArrayList<>(SHOULD_ACCEPT);
        combined.addAll(SHOULD_REJECT);
        for (String email : combined) {
            assertDoesNotThrow(() -> EmailValidator.isValid(email),
                    "isValid() must not throw for: " + email);
        }
    }

    // ── FT-EMAIL-04  Any accepted email contains exactly one '@' ──────────
    @Test
    void acceptedEmailsContainExactlyOneAtSign() {
        for (String email : SHOULD_ACCEPT) {
            if (EmailValidator.isValid(email)) {
                long atCount = email.chars().filter(c -> c == '@').count();
                assertEquals(1, atCount,
                        "Accepted email has unexpected '@' count: " + email);
            }
        }
    }

    // ── FT-EMAIL-05  Fullwidth @ (U+FF20) is not treated as a real @ ──────
    @Test
    void fullwidthAtSignIsRejected() {
        // U+FF20 ＠ looks like @ but is not ASCII 0x40 — must be rejected.
        String fullwidthAt = "user\uFF20example.com";
        assertFalse(EmailValidator.isValid(fullwidthAt),
                "Fullwidth @ (U+FF20) must not be accepted as a valid email separator");
    }

    // ── FT-EMAIL-05b  ReDoS probe — very long valid-charset inputs must not hang
    //   These ARE accepted by the regex (all-ASCII, correct format).
    //   The oracle here is: completes without throwing, not that it rejects.
    @Test
    void longValidEmailsDoNotHangOrThrow() {
        assertDoesNotThrow(() -> EmailValidator.isValid("A".repeat(10_000) + "@example.com"),
                "Very long local-part must not cause ReDoS or stack overflow");
        assertDoesNotThrow(() -> EmailValidator.isValid("user@" + "x".repeat(10_000) + ".com"),
                "Very long domain must not cause ReDoS or stack overflow");
    }

    // ── FT-EMAIL-07  SECURITY FINDING — trim() strips leading control chars ──
    //
    // Root cause: EmailValidator.isValid() calls email.trim() before applying
    // the regex.  Java's String.trim() removes every leading/trailing character
    // whose code point is ≤ U+0020 (the ASCII control range: NUL, SOH, STX …
    // through SP).  This means an attacker can prefix any valid email address
    // with one or more control characters and the validator will silently accept
    // it — the control chars are stripped before the regex ever runs.
    //
    // Impact (CWE-20 — Improper Input Validation):
    //   • The raw, un-trimmed value may be stored in the database or forwarded
    //     to downstream systems (SMTP relay, logging, analytics) while the
    //     validator reported it as clean.
    //   • A value like "\u0001admin@company.com" would pass validation but could
    //     cause header-injection or log-forgery in a system that interprets
    //     control characters.
    //
    // Recommendation: replace trim() with an explicit non-null / non-blank check
    // that does NOT strip characters, then let the regex enforce the full format.
    // Alternatively, extend the regex to reject any input containing ASCII
    // control characters (add (?s)^(?!.*[\x00-\x1F\x7F]).* prefix).
    @Test
    void controlCharPrefixBypassesTrimValidation_SECURITY_FINDING() {
        // SOH (U+0001, code point 1) — stripped by trim() → "user@example.com" → accepted
        String withSoh = "\u0001user@example.com";
        assertTrue(EmailValidator.isValid(withSoh),
                "SECURITY FINDING FT-EMAIL-07: SOH prefix is silently stripped by trim(); " +
                "the validator returns true for \"\\u0001user@example.com\". " +
                "The raw input contains a control character that bypasses format checking.");

        // STX (U+0002) — also ≤ U+0020, same bypass
        String withStx = "\u0002user@example.com";
        assertTrue(EmailValidator.isValid(withStx),
                "SECURITY FINDING FT-EMAIL-07b: STX prefix is silently stripped by trim(); " +
                "the validator returns true for \"\\u0002user@example.com\".");

        // Trailing control char — trim() strips from both ends
        String withTrailingControl = "user@example.com\u0003";
        assertTrue(EmailValidator.isValid(withTrailingControl),
                "SECURITY FINDING FT-EMAIL-07c: trailing ETX (U+0003) is silently stripped " +
                "by trim(); the validator returns true for \"user@example.com\\u0003\".");
    }

    // ── FT-EMAIL-06  Mutational fuzzing — bit-flip on a valid seed ─────────
    @Test
    void mutationalFuzzing_validSeedMutations_neverThrow() {
        String seed = "user@example.com";
        int crashes = 0;

        for (int i = 0; i < seed.length(); i++) {
            char[] mutated = seed.toCharArray();
            mutated[i] = (char) (mutated[i] ^ 0x01);   // single-bit flip
            String mutatedEmail = new String(mutated);
            try {
                EmailValidator.isValid(mutatedEmail);
            } catch (Exception e) {
                crashes++;
                System.err.println("CRASH on mutated input [" + mutatedEmail + "]: " + e);
            }
        }

        assertEquals(0, crashes, crashes + " bit-flip mutations caused exceptions");
    }
}
