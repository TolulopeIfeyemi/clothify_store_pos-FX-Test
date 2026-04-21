package repository.custom.impl;

import entity.User;
import org.junit.jupiter.api.*;
import repository.DaoFactory;
import repository.custom.UserDao;

import java.sql.SQLException;

/**
 * Whitebox JUnit integration tests for UserDaoImpl.
 *
 * Execution order: save → findLastId → find → update →
 *                  find(missing) → update(missing) → save(null) → delete
 *
 * One user row is shared across the suite via {@code testUserId}.
 * {@code @AfterAll} removes it regardless of how the suite ends.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserDAOTest {

    private UserDao userDao;
    private Integer testUserId;

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    @BeforeAll
    void setUp() {
        userDao = DaoFactory.getDaoFactory().getDaoType(DaoFactory.DaoType.USER);
    }

    @AfterAll
    void tearDown() throws SQLException, ClassNotFoundException {
        if (testUserId != null) {
            userDao.delete(testUserId);
        }
    }

    // ------------------------------------------------------------------
    // TC-WB-01  save – happy path
    // Target: UserDaoImpl#save → session.save → commit → return true
    // ------------------------------------------------------------------
    @Test
    @Order(1)
    void testSaveUser() throws SQLException, ClassNotFoundException {
        User user = new User(null, "wb_testuser", "wb_test@example.com", "Secure@123", "user");
        boolean saved = userDao.save(user);

        Assertions.assertTrue(saved, "save() must return true for a valid User");

        testUserId = userDao.findLastId();
        Assertions.assertNotNull(testUserId, "A valid ID must be assigned after save");
        Assertions.assertTrue(testUserId > 0, "Auto-generated ID must be positive");
    }

    // ------------------------------------------------------------------
    // TC-WB-02  findLastId – matches the row just inserted
    // Target: UserDaoImpl#findLastId → DESC query → users.get(0).getId()
    // ------------------------------------------------------------------
    @Test
    @Order(2)
    void testFindLastId() throws SQLException, ClassNotFoundException {
        Integer lastId = userDao.findLastId();

        Assertions.assertNotNull(lastId, "findLastId() must not return null when rows exist");
        Assertions.assertEquals(testUserId, lastId,
                "findLastId() must equal the ID saved in TC-WB-01");
    }

    // ------------------------------------------------------------------
    // TC-WB-03  find – field-level verification of the saved row
    // Target: UserDaoImpl#find → session.get → non-null entity
    // ------------------------------------------------------------------
    @Test
    @Order(3)
    void testFindUser() throws SQLException, ClassNotFoundException {
        User found = userDao.find(testUserId);

        Assertions.assertNotNull(found, "find() must return a User for a valid ID");
        Assertions.assertEquals("wb_testuser",       found.getUser_name());
        Assertions.assertEquals("wb_test@example.com", found.getEmail());
        Assertions.assertEquals("user",              found.getUser_type());
    }

    // ------------------------------------------------------------------
    // TC-WB-04  update – all fields changed and persisted
    // Target: UserDaoImpl#update → existingUser != null → setters → commit
    // ------------------------------------------------------------------
    @Test
    @Order(4)
    void testUpdateUser() throws SQLException, ClassNotFoundException {
        User updated = new User(testUserId, "wb_updated", "wb_updated@example.com", "NewPass@456", "admin");
        boolean result = userDao.update(updated, testUserId);

        Assertions.assertTrue(result, "update() must return true when the target row exists");

        User persisted = userDao.find(testUserId);
        Assertions.assertNotNull(persisted);
        Assertions.assertEquals("wb_updated",             persisted.getUser_name());
        Assertions.assertEquals("wb_updated@example.com", persisted.getEmail());
        Assertions.assertEquals("NewPass@456",            persisted.getPassword());
        Assertions.assertEquals("admin",                  persisted.getUser_type());
    }

    // ------------------------------------------------------------------
    // TC-WB-05  find – non-existent id returns null
    // Target: UserDaoImpl#find → session.get → null
    // ------------------------------------------------------------------
    @Test
    @Order(5)
    void testFindNonExistentUser() throws SQLException, ClassNotFoundException {
        User found = userDao.find(-1);
        Assertions.assertNull(found, "find() must return null for an ID that does not exist");
    }

    // ------------------------------------------------------------------
    // TC-WB-06  update – non-existent id returns false
    // Target: UserDaoImpl#update → existingUser == null → return false (no commit)
    // ------------------------------------------------------------------
    @Test
    @Order(6)
    void testUpdateNonExistentUser() throws SQLException, ClassNotFoundException {
        User ghost = new User(-1, "nobody", "nobody@example.com", "pass", "user");
        boolean result = userDao.update(ghost, -1);
        Assertions.assertFalse(result,
                "update() must return false when the target row does not exist");
    }

    // ------------------------------------------------------------------
    // TC-WB-07  save – null fields trigger exception and rollback
    // Target: UserDaoImpl#save → exception branch → transaction.rollback()
    // ------------------------------------------------------------------
    @Test
    @Order(7)
    void testSaveUserWithNullFields() {
        User invalid = new User(null, null, null, null, null);
        Assertions.assertThrows(Exception.class,
                () -> userDao.save(invalid),
                "Persisting a User with null required fields must throw an exception");
    }

    // ------------------------------------------------------------------
    // TC-WB-08  delete – happy path; row absent afterwards
    // Target: UserDaoImpl#delete → user != null → session.delete → commit
    // ------------------------------------------------------------------
    @Test
    @Order(8)
    void testDeleteUser() throws SQLException, ClassNotFoundException {
        boolean deleted = userDao.delete(testUserId);
        Assertions.assertTrue(deleted, "delete() must return true for an existing ID");

        User afterDelete = userDao.find(testUserId);
        Assertions.assertNull(afterDelete, "find() must return null after deletion");

        testUserId = null;
    }
}
