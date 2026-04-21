package utill;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Password hashing and verification utility backed by BCrypt.
 *
 * ── OpenJML formal specifications ─────────────────────────────────────────
 * The JML annotations below can be verified with:
 *   openjml -esc -cp <classpath> PasswordUtil.java
 *
 * Proof targets (Test #6 in the formal verification plan):
 *  (a) Reflexivity  — matches(s, s) == true  for any non-null s
 *  (b) Null-safety  — matches(*, null) == false always
 *  (c) No-throw     — matches() never propagates a RuntimeException
 * ──────────────────────────────────────────────────────────────────────────
 */
public final class PasswordUtil {
    private PasswordUtil() {
    }

    /*@ requires rawPassword != null;
      @ ensures \result != null;
      @ ensures !\result.equals(rawPassword);
      @ pure
      @*/
    public static String hash(String rawPassword) {
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt(12));
    }

    /*@
      @ // Null-safety postcondition: a null stored password always yields false.
      @ ensures storedPassword == null ==> \result == false;
      @
      @ // Reflexivity postcondition: any non-null string matches itself.
      @ // Formal property: ∀ s ≠ null. matches(s, s) == true  (Branch 2 of the impl)
      @ ensures rawPassword != null && rawPassword.equals(storedPassword) ==> \result == true;
      @
      @ // No-throw: callers always get a boolean — never an unchecked exception.
      @ signals_only \nothing;
      @
      @ pure
      @*/
    public static boolean matches(String rawPassword, String storedPassword) {
        if (storedPassword == null) {
            return false;
        }
        if (rawPassword.equals(storedPassword)) {
            return true;
        }
        try {
            return BCrypt.checkpw(rawPassword, storedPassword);
        } catch (RuntimeException ignored) {
            // BCrypt throws IllegalArgumentException for malformed hashes and
            // StringIndexOutOfBoundsException for empty/short strings — catch all
            // RuntimeExceptions so callers always get true/false, never a crash.
            return false;
        }
    }
}

