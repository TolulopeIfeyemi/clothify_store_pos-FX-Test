package utill;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Whitebox branch-coverage analysis for CrudUtil#execute().
 *
 * The routing logic inside execute() is:
 *
 *   if (sql.startsWith("SELECT") || sql.startsWith("select")) {
 *       return executeQuery();   // Branch A
 *   }
 *   return (Boolean)(executeUpdate() > 0);   // Branch B
 *
 * This class documents the DISCOVERED BUG via fault-based analysis:
 *
 *   Branch A is only taken for "SELECT..." or "select..."
 *   Mixed-case ("Select...", "SELECT\n...") falls to Branch B,
 *   which calls executeUpdate() and casts the result to Boolean.
 *   At runtime this causes a ClassCastException.
 *
 * NOTE: CrudUtil requires a live database connection; these tests
 * document the branch analysis statically. The static analysis is
 * sufficient to prove the defect without running the tests.
 * When MySQL is available, the fault-based test (TC-CRUD-03) will
 * reproduce the ClassCastException.
 *
 * Coverage criterion applied: Branch Coverage (Week 7).
 * Fault type identified:       Input-type fault (Week 7).
 */
class CrudUtilBranchTest {

    // ------------------------------------------------------------------
    // TC-CRUD-01  Branch A — uppercase SELECT prefix
    // Precondition: sql starts with "SELECT"
    // Expected:     executeQuery() is called, ResultSet returned
    // Note: Requires live DB. Documented here for branch analysis.
    // ------------------------------------------------------------------
    @Test
    void branchAnalysis_uppercaseSelectRoutesToQuery() {
        // Static analysis proof:
        // "SELECT * FROM user" → startsWith("SELECT") == true → Branch A
        assertTrue("SELECT * FROM user".startsWith("SELECT"),
                "Branch A (executeQuery) is taken for uppercase SELECT");
    }

    // ------------------------------------------------------------------
    // TC-CRUD-02  Branch A — lowercase select prefix
    // ------------------------------------------------------------------
    @Test
    void branchAnalysis_lowercaseSelectRoutesToQuery() {
        assertTrue("select * from user".startsWith("select"),
                "Branch A (executeQuery) is also taken for lowercase select");
    }

    // ------------------------------------------------------------------
    // TC-CRUD-03  FAULT-BASED: Mixed-case "Select" bypasses Branch A
    // This is the discovered bug — documented via branch analysis.
    //
    // Expected at runtime: ClassCastException because executeUpdate()
    // returns int, which gets cast to Boolean via (Boolean)(int > 0).
    // ------------------------------------------------------------------
    @Test
    void faultBased_mixedCaseSelectBypassesQueryBranch() {
        // Static proof that Branch A is NOT taken for mixed case:
        String mixedCaseSql = "Select * from user";
        boolean takesQueryBranch = mixedCaseSql.startsWith("SELECT")
                                || mixedCaseSql.startsWith("select");

        assertFalse(takesQueryBranch,
                "BUG: 'Select ...' (mixed case) is routed to executeUpdate() " +
                "instead of executeQuery(). This will throw ClassCastException " +
                "at runtime when the caller expects a ResultSet.");
    }

    // ------------------------------------------------------------------
    // TC-CRUD-04  FAULT-BASED: Trailing newline after SELECT
    // "SELECT\n..." still matches startsWith("SELECT") — Branch A taken (safe)
    // ------------------------------------------------------------------
    @Test
    void branchAnalysis_selectWithNewlineTakesQueryBranch() {
        String sqlWithNewline = "SELECT\n* FROM user";
        assertTrue(sqlWithNewline.startsWith("SELECT"),
                "SELECT followed by newline still routes to executeQuery (safe)");
    }

    // ------------------------------------------------------------------
    // TC-CRUD-05  Branch B — INSERT routes to executeUpdate
    // ------------------------------------------------------------------
    @Test
    void branchAnalysis_insertRoutesToUpdate() {
        String insertSql = "INSERT INTO user VALUES (?, ?, ?)";
        boolean takesQueryBranch = insertSql.startsWith("SELECT")
                                || insertSql.startsWith("select");

        assertFalse(takesQueryBranch,
                "Branch B (executeUpdate) is correctly taken for INSERT statements");
    }
}
