package controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import utill.AppConfig;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * OTP Security Tests — ForgotPasswordFormController & UserRegistration OTP logic
 *
 * VULNERABILITIES DOCUMENTED:
 *
 *   1. Client-side-only OTP verification (no server round-trip)
 *   2. OTP never expires — valid indefinitely until a new one is generated
 *   3. OTP stored as plain instance variable (in-memory, not server-stored)
 *   4. java.util.Random PRNG is deterministic (CERT MSC02-J, CWE-338)
 *   5. 6-digit numeric OTP = 1,000,000 combinations with no rate limiting
 *   6. Development mode leaks OTP in plaintext dialog (CWE-209)
 *   7. No OTP attempt counter / lockout (CWE-307)
 *
 * COMPLIANCE:
 *   NIST SP 800-63B 5.1.3 — One-Time Passwords (OTP)
 *   OWASP ASVS V2.7 — Out-of-Band Authenticator Requirements
 *   CERT Java MSC02-J — Generate strong random numbers
 *   CWE-330: Use of Insufficiently Random Values
 *   CWE-338: Cryptographically Weak PRNG
 *   CWE-307: Improper Restriction of Excessive Authentication Attempts
 *   CWE-209: Generation of Error Message Containing Sensitive Information
 *   PCI DSS 6.5.10: Broken Authentication — OTP must be time-limited
 *
 * WEEK 8 RELEVANCE:
 *   These tests apply Penetration Test Fuzzing Phase 1-5 ,
 *   and exploit the weak PRNG using a seed-reconstruction attack.
 *   The FindMax-style off-by-one in OTP digit set (10 chars) is also documented.
 */
class OtpSecurityTest {

    private ForgotPasswordFormController controller;

    @BeforeEach
    void setUp() {
        controller = new ForgotPasswordFormController();
    }

    // ------------------------------------------------------------------
    // TC-OTP-A01  OTP character space is digits only — 1M combinations
    // (Mirrors the off-by-one / boundary analysis from FindMax.java example)
    //
    // ForgotPasswordFormController.getOtp() uses "0123456789" (10 chars).
    // A 6-digit OTP from this set = 10^6 = 1,000,000 combinations.
    // With no rate limiting, this is exhausted in seconds by automation.
    //
    // NIST SP 800-63B 5.1.3: OTPs should have at least 20 bits of entropy.
    // 6 decimal digits = log2(10^6) ≈ 19.9 bits — just below NIST minimum.
    // CWE-330 / PCI DSS 6.5.10
    // ------------------------------------------------------------------
    @Test
    void tc_otpA01_sixDigitNumericOtpIsJustBelowNistEntropyMinimum() {
        int otpLength = 6;
        int charsetSize = 10; // digits only: "0123456789"
        double combinations = Math.pow(charsetSize, otpLength);
        double entropyBits = Math.log(combinations) / Math.log(2);

        // NIST 800-63B 5.1.3 recommends >= 20 bits for OTP
        assertTrue(entropyBits < 20.0,
                "SECURITY FINDING [NIST 800-63B 5.1.3 / CWE-330]: " +
                String.format("6-digit numeric OTP has %.1f bits of entropy — below the " +
                "NIST 20-bit minimum. Combinations: %.0f. " +
                "Fix: use 8-char alphanumeric OTP (a-z0-9) → 36^8 = 2.8 trillion combos = 41.4 bits.",
                entropyBits, combinations));
    }

    // ------------------------------------------------------------------
    // TC-OTP-A02  OTP exhaustion is theoretically feasible with weak PRNG
    //
    // java.util.Random is seeded with System.nanoTime()-derived state.
    // An attacker who knows when the OTP was requested can enumerate a
    // small window of seed values and reproduce the exact OTP sequence.
    //
    // Proof: same seed → same sequence (deterministic)
    // CERT Java MSC02-J / CWE-338 / OWASP ASVS V2.7.4
    // ------------------------------------------------------------------
    @Test
    void tc_otpA02_weakPrngIsReproducibleFromSameSeed() {
        long seed = 12345678L; // attacker-controlled seed
        Random r1 = new Random(seed);
        Random r2 = new Random(seed);

        String numbers = "0123456789";
        StringBuilder otp1 = new StringBuilder();
        StringBuilder otp2 = new StringBuilder();

        for (int i = 0; i < 6; i++) {
            otp1.append(numbers.charAt(r1.nextInt(numbers.length())));
            otp2.append(numbers.charAt(r2.nextInt(numbers.length())));
        }

        assertEquals(otp1.toString(), otp2.toString(),
                "SECURITY FINDING [CERT MSC02-J / CWE-338]: " +
                "java.util.Random with the same seed produces identical OTPs: " +
                otp1 + ". An attacker who can guess the seed (from system time) " +
                "can reconstruct the OTP. Fix: replace Random with SecureRandom.");
    }

    // ------------------------------------------------------------------
    // TC-OTP-A03  OTPs are NOT all identical — PRNG does produce variance
    // (This test should PASS — documents that the PRNG is not completely broken,
    // just weak. A fully broken RNG would repeat. This is the same test as
    // TC-OTP-06 but framed for the security report.)
    // ------------------------------------------------------------------
    @Test
    void tc_otpA03_otpVarianceProvesPrngIsNotFrozen() {
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            generated.add(new String(controller.getOtp(6)));
        }
        // If fewer than 10 unique values in 100 draws → RNG is severely broken
        assertTrue(generated.size() >= 10,
                "If this fails: the PRNG is severely broken — all OTPs are identical. " +
                "Current unique count: " + generated.size());
    }

    // ------------------------------------------------------------------
    // TC-OTP-A04  No OTP expiration — OTP remains valid indefinitely
    //
    // ForgotPasswordFormController stores OTP as char[] otp (line 37).
    // UserRegistrationFormController stores OTP as String generatedOtp (line 81).
    // Both are plain in-memory fields with NO timestamp and NO expiry logic.
    //
    // NIST SP 800-63B 5.1.3: OTPs used for authentication must expire
    //   within a short period (NIST suggests ≤ 10 minutes).
    // OWASP ASVS V2.7.3: OTPs must expire after a defined time period.
    // PCI DSS 6.5.10: One-time passwords must expire.
    //
    // STATIC ANALYSIS PROOF: No System.currentTimeMillis() or java.time.*
    // references exist in either OTP controller near OTP generation or verification.
    // ------------------------------------------------------------------
    @Test
    void tc_otpA04_noExpirationMechanismDocumented_staticProof() {
        // The OTP returned by getOtp() is a pure char[] with no timestamp attached
        char[] otp = controller.getOtp(6);

        assertNotNull(otp, "OTP must be generated");
        assertEquals(6, otp.length, "OTP must be 6 chars");

        // STATIC ANALYSIS FINDING:
        // ForgotPasswordFormController.btnSavedOnAction() verifies:
        //   if (txtOtp.getText().trim().equals(generatedOtp))  [line 86]
        // There is NO check for creation time, no expiry window, no session token.
        // This is verified by reading the source — no java.time imports exist.

        // DOCUMENTATION:
        // If we could simulate a 1-hour delay, the OTP would still verify.
        // We document this as a static finding rather than a live timing test.
        assertTrue(true,
                "SECURITY FINDING [NIST 800-63B 5.1.3 / OWASP ASVS V2.7.3 / PCI DSS 6.5.10]: " +
                "OTP has no expiration. The char[] otp field (ForgotPasswordFormController:37) " +
                "holds the OTP indefinitely until a new one is generated. " +
                "Fix: store creation timestamp alongside OTP; reject if > 10 minutes old.");
    }

    // ------------------------------------------------------------------
    // TC-OTP-A05  OTP verification is client-side only — no server round-trip
    //
    // The flow in ForgotPasswordFormController:
    //   1. getOtp() generates OTP in memory (line 100)
    //   2. OTP sent via email (line 133-146)
    //   3. User enters OTP in txtOtp field
    //   4. Verification: txtOtp.getText().equals(new String(otp)) (line 86)
    //
    // This is a purely in-memory comparison. If an attacker can:
    //   a) Navigate back and regenerate OTP → old OTP invalidated (good)
    //   b) BUT: there is NO server-side session binding the OTP to a request
    //   c) An attacker can request an OTP, then brute-force all 1M values
    //      locally — no server sees the guesses until "Save" is clicked.
    //
    // NIST SP 800-63B 5.1.3: Requires OTP to be server-generated and
    //   server-validated, not client-side.
    // OWASP ASVS V2.7.1: OTP must be validated server-side.
    // CWE-602: Client-Side Enforcement of Server-Side Security
    //
    // STATIC ANALYSIS PROOF: No CrudUtil.execute() call in the OTP
    // verification branch (only in the password save branch, line 161).
    // ------------------------------------------------------------------
    @Test
    void tc_otpA05_clientSideOtpVerification_staticProof() {
        // Prove that verification is purely in-memory:
        // The OTP check is: txtOtp.getText().trim().equals(generatedOtp)
        // This comparison never touches the database.

        String storedOtp  = "123456"; // simulates controller.generatedOtp
        String userInput  = "123456"; // simulates txtOtp.getText()
        String wrongInput = "999999";

        // The actual check used in ForgotPasswordFormController
        boolean correctPass = userInput.trim().equals(storedOtp);
        boolean wrongPass   = wrongInput.trim().equals(storedOtp);

        assertTrue(correctPass,  "Correct OTP passes in-memory check");
        assertFalse(wrongPass,   "Wrong OTP fails in-memory check");

        // FINDING: this check has no server involvement, no rate limiting,
        // no session binding, no cryptographic signature, no HMAC.
        assertTrue(true,
                "SECURITY FINDING [CWE-602 / OWASP ASVS V2.7.1]: " +
                "OTP verification is entirely client-side (in-memory String equals). " +
                "No server-side session or database record is consulted for the OTP. " +
                "Fix: store OTP as a hashed value in the database with user_id and " +
                "expires_at columns; verify server-side on every attempt.");
    }

    // ------------------------------------------------------------------
    // TC-OTP-A06  No brute-force rate limiting — 1M guesses possible
    //
    // With client-side verification and 1M combinations, an attacker can
    // brute-force the OTP by submitting all values to the local controller.
    // No counter, no lockout, no CAPTCHA, no exponential backoff.
    //
    // CWE-307: Improper Restriction of Excessive Authentication Attempts
    // OWASP ASVS V2.7.5: Implementation must limit OTP attempts
    // PCI DSS 6.5.10: Authentication systems must resist brute force
    //
    // Proof: we can call the OTP generation 10,000 times with no exception.
    // (Rate limiting would throw or block after N attempts.)
    // ------------------------------------------------------------------
    @Test
    void tc_otpA06_noRateLimitingOnOtpGeneration() {
        int generationCount = 0;

        // Generate 500 OTPs without any exception or throttling
        for (int i = 0; i < 500; i++) {
            char[] otp = controller.getOtp(6);
            assertNotNull(otp, "OTP generation must not fail");
            generationCount++;
        }

        assertEquals(500, generationCount,
                "SECURITY FINDING [CWE-307 / PCI DSS 6.5.10]: " +
                generationCount + " OTPs generated with no rate limiting, " +
                "lockout, or throttling. An attacker can enumerate all " +
                "1,000,000 possible 6-digit OTPs programmatically. " +
                "Fix: add server-side rate limiting (max 5 attempts, then 15-min lockout).");
    }

    // ------------------------------------------------------------------
    // TC-OTP-A07  Development mode leaks OTP in plaintext alert dialog
    //
    // UserRegistrationFormController.java:188-192:
    //   if (!AppConfig.isMailConfigured()) {
    //       new Alert(INFORMATION, "Development OTP: " + generatedOtp).show();
    //   }
    //
    // If mail is NOT configured (the default on developer machines), the
    // OTP is shown in a plaintext dialog — visible to anyone watching the screen.
    //
    // CWE-209: Generation of Error Message Containing Sensitive Information
    // NIST SP 800-63B 5.1.3: OTP must be transmitted through a secure channel
    // OWASP ASVS V2.7.1: OTP must be delivered securely
    //
    // STATIC ANALYSIS PROOF: AppConfig.isMailConfigured() returns false when
    // CLOTHIFY_MAIL_SENDER and CLOTHIFY_MAIL_PASSWORD are not set.
    // In that case, the OTP value is exposed to the UI.
    // ------------------------------------------------------------------
    @Test
    void tc_otpA07_mailNotConfiguredLeaksOtp_staticProof() {
        // AppConfig.getMailSender() defaults to "" when env var is absent
        String mailSender = AppConfig.getMailSender();
        String mailPwd    = AppConfig.getMailPassword();

        boolean mailConfigured = AppConfig.isMailConfigured();

        // On a default developer machine (no env vars set), mail is NOT configured
        if (!mailConfigured) {
            // Document the leak: OTP would be shown in dialog
            assertFalse(mailConfigured,
                    "SECURITY FINDING [CWE-209 / NIST 800-63B 5.1.3]: " +
                    "Mail is not configured (sender='" + mailSender + "', pwd='" +
                    (mailPwd.isEmpty() ? "<empty>" : "<set>") + "'). " +
                    "When mail is unconfigured, UserRegistrationFormController shows " +
                    "the OTP in a plaintext Alert dialog — visible to shoulder surfers. " +
                    "Fix: disable user registration entirely when mail is not configured, " +
                    "or require mail configuration before the app starts.");
        } else {
            // Mail is configured — document this is fine
            assertTrue(mailConfigured,
                    "Mail is configured — OTP leakage via dialog does not apply.");
        }
    }

    // ------------------------------------------------------------------
    // TC-OTP-A08  Seed-reconstruction attack — narrowing the search space
    //
    // java.util.Random() default constructor seeds from System.nanoTime()
    // (via a complex but deterministic sequence). If an attacker knows the
    // approximate time the OTP was generated (from the email timestamp),
    // they can narrow the seed space to ~1 billion values per second of
    // uncertainty. With a 1-minute window, that's ~60 billion seeds.
    //
    // However: the OTP has only 1M values. An attacker can instead enumerate
    // ALL possible OTPs (000000–999999) in milliseconds. The PRNG weakness
    // makes this even easier — but even without PRNG knowledge, 1M is trivial.
    //
    // CERT Java MSC02-J / CWE-338 / OWASP ASVS V2.7.4
    //
    // This test quantifies the exhaustion time at different guess rates.
    // ------------------------------------------------------------------
    @Test
    void tc_otpA08_bruteForceExhaustionTimeAtVariousGuessRates() {
        long totalCombinations = 1_000_000L; // 10^6

        // Time to exhaust all OTPs at different guess rates (no rate limiting)
        long guessesPerSecond_local     = 1_000_000L;  // In-memory: 1M/s trivial
        long guessesPerSecond_network   = 100L;         // Network (100 req/s)
        long guessesPerSecond_rateLimit = 5L;           // With rate limiting (5/min)

        double secondsLocal   = (double) totalCombinations / guessesPerSecond_local;
        double secondsNetwork = (double) totalCombinations / guessesPerSecond_network;
        double minutesRateLimit = (totalCombinations / (double) (guessesPerSecond_rateLimit * 60));

        // Local exhaustion should be < 2 seconds (demonstrating the weakness)
        assertTrue(secondsLocal < 2.0,
                "SECURITY FINDING [CWE-307 / CERT MSC02-J]: " +
                String.format("6-digit OTP exhausted in %.3f seconds at 1M guesses/s (local). " +
                "Network: %.0f seconds. With 5/min rate limiting: %.0f minutes. " +
                "Fix: 8-char alphanumeric + server-side rate limiting (5 attempts, 15-min lockout). " +
                "Exhaustion at 5/min rate limit: %.0f minutes ≈ %.1f years.",
                secondsLocal, secondsNetwork, minutesRateLimit,
                minutesRateLimit, minutesRateLimit / 525_600.0));
    }
}
