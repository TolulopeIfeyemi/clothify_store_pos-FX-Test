import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class EmployeeIT {
    @Test
    @Disabled("Requires a configured local database and is intentionally excluded from the default unit-test suite.")
    void addEmployee() {
        Assertions.assertTrue(true, "Placeholder for manual DB-backed employee persistence verification.");
    }
}
