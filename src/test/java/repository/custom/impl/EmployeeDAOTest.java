package repository.custom.impl;

import dto.EmployeeDto;
import dto.tm.EmployeeTM;
import javafx.collections.ObservableList;
import org.junit.jupiter.api.*;
import repository.DaoFactory;
import repository.custom.EmployeeDao;

import java.sql.SQLException;

/**
 * Whitebox JUnit integration tests for EmployeeDaoImpl.
 *
 * Execution order: save → findLastId → find → findAll → update →
 *                  find(missing) → update(missing) → delete
 *
 * One employee row is shared via {@code testEmpId}.
 * {@code @AfterAll} removes it regardless of how the suite ends.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class EmployeeDAOTest {

    private EmployeeDao employeeDao;
    private Integer testEmpId;

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    @BeforeAll
    void setUp() {
        employeeDao = DaoFactory.getDaoFactory().getDaoType(DaoFactory.DaoType.EMPLOYEE);
    }

    @AfterAll
    void tearDown() throws SQLException, ClassNotFoundException {
        if (testEmpId != null) {
            employeeDao.delete(testEmpId);
        }
    }

    // ------------------------------------------------------------------
    // TC-EMP-01  save – happy path
    // Target: EmployeeDaoImpl#save → persist → commit → true
    // ------------------------------------------------------------------
    @Test
    @Order(1)
    void testSaveEmployee() throws SQLException, ClassNotFoundException {
        EmployeeDto dto = new EmployeeDto(
                "Alice Smith", "Ms", "199012345678",
                "12 Main St", "1990-05-20",
                "0712345678", "ACC-001", "City Bank"
        );

        boolean saved = employeeDao.save(dto);
        Assertions.assertTrue(saved, "save() must return true for a valid EmployeeDto");

        testEmpId = employeeDao.findLastId();
        Assertions.assertNotNull(testEmpId);
        Assertions.assertTrue(testEmpId > 0, "Auto-generated empId must be positive");
    }

    // ------------------------------------------------------------------
    // TC-EMP-02  findLastId – matches the row just inserted
    // Target: EmployeeDaoImpl#findLastId → max(empId) → int value
    // ------------------------------------------------------------------
    @Test
    @Order(2)
    void testFindLastId() throws SQLException, ClassNotFoundException {
        Integer lastId = employeeDao.findLastId();

        Assertions.assertNotNull(lastId);
        Assertions.assertEquals(testEmpId, lastId,
                "findLastId() must equal the empId saved in TC-EMP-01");
    }

    // ------------------------------------------------------------------
    // TC-EMP-03  find – field-level verification
    // Target: EmployeeDaoImpl#find → session.get → non-null → toDto()
    // ------------------------------------------------------------------
    @Test
    @Order(3)
    void testFindEmployee() throws SQLException, ClassNotFoundException {
        EmployeeDto found = employeeDao.find(testEmpId);

        Assertions.assertNotNull(found, "find() must return a DTO for a valid empId");
        Assertions.assertEquals("Alice Smith",  found.getName());
        Assertions.assertEquals("Ms",           found.getTitle());
        Assertions.assertEquals("199012345678", found.getNic());
        Assertions.assertEquals("12 Main St",   found.getAddress());
        Assertions.assertEquals("0712345678",   found.getContact());
        Assertions.assertEquals("ACC-001",      found.getBankAccountNo());
        Assertions.assertEquals("City Bank",    found.getBankBranch());
    }

    // ------------------------------------------------------------------
    // TC-EMP-04  findAll – list non-null, non-empty, contains saved row
    // Target: EmployeeDaoImpl#findAll → HQL → FXCollections list → toTableModel()
    // ------------------------------------------------------------------
    @Test
    @Order(4)
    void testFindAll() throws SQLException, ClassNotFoundException {
        ObservableList<EmployeeTM> all = employeeDao.findAll();

        Assertions.assertNotNull(all, "findAll() must never return null");
        Assertions.assertFalse(all.isEmpty(), "findAll() must return at least the saved employee");

        boolean containsSaved = all.stream()
                .anyMatch(tm -> tm.getEmpId().equals(testEmpId));
        Assertions.assertTrue(containsSaved,
                "findAll() must include the employee saved in TC-EMP-01");
    }

    // ------------------------------------------------------------------
    // TC-EMP-05  update – all fields changed and persisted
    // Target: EmployeeDaoImpl#update → existingEmployee != null → setters → commit
    // ------------------------------------------------------------------
    @Test
    @Order(5)
    void testUpdateEmployee() throws SQLException, ClassNotFoundException {
        EmployeeDto updated = new EmployeeDto(
                "Alice Johnson", "Mrs", "199012345678",
                "99 Park Ave", "1990-05-20",
                "0799999999", "ACC-999", "National Bank"
        );

        boolean result = employeeDao.update(updated, testEmpId);
        Assertions.assertTrue(result, "update() must return true when the employee exists");

        EmployeeDto persisted = employeeDao.find(testEmpId);
        Assertions.assertNotNull(persisted);
        Assertions.assertEquals("Alice Johnson", persisted.getName());
        Assertions.assertEquals("Mrs",           persisted.getTitle());
        Assertions.assertEquals("99 Park Ave",   persisted.getAddress());
        Assertions.assertEquals("0799999999",    persisted.getContact());
        Assertions.assertEquals("ACC-999",       persisted.getBankAccountNo());
        Assertions.assertEquals("National Bank", persisted.getBankBranch());
    }

    // ------------------------------------------------------------------
    // TC-EMP-06  find – non-existent id returns null
    // Target: EmployeeDaoImpl#find → session.get → null → return null
    // ------------------------------------------------------------------
    @Test
    @Order(6)
    void testFindNonExistentEmployee() throws SQLException, ClassNotFoundException {
        EmployeeDto found = employeeDao.find(-1);
        Assertions.assertNull(found, "find() must return null for an id that does not exist");
    }

    // ------------------------------------------------------------------
    // TC-EMP-07  update – non-existent id returns false
    // Target: EmployeeDaoImpl#update → existingEmployee == null → rollback → false
    // ------------------------------------------------------------------
    @Test
    @Order(7)
    void testUpdateNonExistentEmployee() throws SQLException, ClassNotFoundException {
        EmployeeDto ghost = new EmployeeDto(
                "Ghost", "Mr", "000000000000",
                "Nowhere", "2000-01-01",
                "0700000000", "N/A", "N/A"
        );
        boolean result = employeeDao.update(ghost, -1);
        Assertions.assertFalse(result,
                "update() must return false when no employee has the given id");
    }

    // ------------------------------------------------------------------
    // TC-EMP-08  delete – happy path; row absent afterwards
    // Target: EmployeeDaoImpl#delete → employee != null → session.remove → commit
    // ------------------------------------------------------------------
    @Test
    @Order(8)
    void testDeleteEmployee() throws SQLException, ClassNotFoundException {
        boolean deleted = employeeDao.delete(testEmpId);
        Assertions.assertTrue(deleted, "delete() must return true for an existing empId");

        EmployeeDto afterDelete = employeeDao.find(testEmpId);
        Assertions.assertNull(afterDelete, "find() must return null after deletion");

        testEmpId = null;
    }
}
