package utill;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {
    @Test
    void hashCreatesABcryptValueThatMatchesTheOriginalPassword() {
        String rawPassword = "P@ssw0rd123";

        String hashedPassword = PasswordUtil.hash(rawPassword);

        assertNotNull(hashedPassword);
        assertNotEquals(rawPassword, hashedPassword);
        assertTrue(PasswordUtil.matches(rawPassword, hashedPassword));
    }

    @Test
    void matchesSupportsLegacyPlainTextPasswords() {
        assertTrue(PasswordUtil.matches("admin123", "admin123"));
        assertFalse(PasswordUtil.matches("admin123", "different"));
    }
}

