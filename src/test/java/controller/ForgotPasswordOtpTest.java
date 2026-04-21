package controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Whitebox branch-coverage + fault-based tests for
 * ForgotPasswordFormController#getOtp(int len).
 *
 * getOtp() has one loop with three loop-coverage cases:
 *   - zero iterations  (len = 0)
 *   - one iteration    (len = 1)
 *   - N iterations     (len = 6, normal case)
 *
 * Additionally, a fault-based test probes the negative-length fault.
 *
 * SECURITY FINDING (documented for course report):
 *   java.util.Random is NOT cryptographically secure.
 *   An attacker who knows the seed (e.g. via timing or System.nanoTime())
 *   can predict all OTP values.
 *   Fix: replace Random with java.security.SecureRandom.
 */
class ForgotPasswordOtpTest {

    // We test getOtp() in isolation — it has no JavaFX dependencies.
    private ForgotPasswordFormController controller;

    @BeforeEach
    void setUp() {
        controller = new ForgotPasswordFormController();
    }

    // ------------------------------------------------------------------
    // TC-OTP-01  len = 6 → 6-char string of digits (normal happy path)
    // Loop coverage: N iterations
    // ------------------------------------------------------------------
    @Test
    void getOtpReturns6Digits() {
        char[] otp = controller.getOtp(6);

        assertNotNull(otp);
        assertEquals(6, otp.length, "OTP must be exactly 6 characters");
        for (char c : otp) {
            assertTrue(Character.isDigit(c),
                    "Every OTP character must be a digit (0-9), found: " + c);
        }
    }

    // ------------------------------------------------------------------
    // TC-OTP-02  len = 0 → empty array (loop never executes)
    // Loop coverage: zero iterations
    // ------------------------------------------------------------------
    @Test
    void getOtpLenZeroReturnsEmptyArray() {
        char[] otp = controller.getOtp(0);

        assertNotNull(otp);
        assertEquals(0, otp.length, "len=0 must return an empty char array");
    }

    // ------------------------------------------------------------------
    // TC-OTP-03  len = 1 → single-char array (loop executes once)
    // Loop coverage: one iteration
    // ------------------------------------------------------------------
    @Test
    void getOtpLenOneReturnsSingleDigit() {
        char[] otp = controller.getOtp(1);

        assertNotNull(otp);
        assertEquals(1, otp.length);
        assertTrue(Character.isDigit(otp[0]));
    }

    // ------------------------------------------------------------------
    // TC-OTP-04  Characters are drawn only from "0123456789"
    // Equivalence partition: valid digit set
    // ------------------------------------------------------------------
    @Test
    void getOtpContainsOnlyDigits() {
        // Run 50 times to reduce probability of accidental pass
        for (int trial = 0; trial < 50; trial++) {
            char[] otp = controller.getOtp(6);
            for (char c : otp) {
                assertTrue(c >= '0' && c <= '9',
                        "Non-digit character found: '" + c + "'");
            }
        }
    }

    // ------------------------------------------------------------------
    // TC-OTP-05  FAULT-BASED: len = -1 must NOT silently succeed
    // Expected: NegativeArraySizeException (documents the unguarded fault)
    // ------------------------------------------------------------------
    @Test
    void getOtpNegativeLenThrowsException() {
        assertThrows(NegativeArraySizeException.class,
                () -> controller.getOtp(-1),
                "getOtp() with a negative length should throw NegativeArraySizeException " +
                "— input validation is missing");
    }

    // ------------------------------------------------------------------
    // TC-OTP-06  SECURITY: OTPs are not all identical (basic randomness check)
    // Documents the java.util.Random weakness for the course report.
    // A predictable RNG would generate the same sequence on the same seed.
    // ------------------------------------------------------------------
    @Test
    void getOtpProducesVariedValues() {
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 20; i++) {
            generated.add(new String(controller.getOtp(6)));
        }
        // With a 6-digit OTP drawn from 10 digits, P(collision in 20 draws) ≈ 0.0002
        // If we get fewer than 5 unique values, something is wrong with the RNG.
        assertTrue(generated.size() >= 5,
                "SECURITY NOTICE: java.util.Random may produce predictable values. " +
                "Replace with java.security.SecureRandom.");
    }
}
