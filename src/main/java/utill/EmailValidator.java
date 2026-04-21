package utill;

/**
 * Stateless email-format validator extracted from UserRegistrationFormController.
 *
 * Isolation reason: the controller embeds the regex inline, making it untestable
 * without a JavaFX runtime. Extracting it here lets JQF/fuzzing tools target the
 * pure validation logic directly (Test #3 in the formal verification plan).
 *
 * Known limitation: the regex accepts only ASCII local-parts and domain labels.
 * RFC 5321 addresses that include quoted locals (e.g. "user name"@example.com),
 * IP literals, or Unicode (IDN) hostnames will be rejected. This is intentional
 * for the POS context but is documented here so that a fuzzer can confirm the
 * boundary.
 */
public final class EmailValidator {

    // Matches: one-or-more allowed chars @ one-or-more allowed chars . one-or-more allowed chars
    static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";

    private EmailValidator() {
    }

    /**
     * Returns {@code true} if {@code email} matches the application's accepted
     * email format; {@code false} for {@code null}, blank, or non-matching input.
     */
    public static boolean isValid(String email) {
        return email != null && !email.trim().isEmpty() && email.trim().matches(EMAIL_REGEX);
    }
}
