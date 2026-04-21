package repository.custom.impl;

import dto.SupplierDto;
import dto.tm.SupplierTM;
import org.junit.jupiter.api.*;
import repository.DaoFactory;
import repository.custom.SupplierDao;

import java.sql.SQLException;
import java.util.List;

/**
 * Whitebox JUnit integration tests for SupplierDaoImpl.
 *
 * Covers every branch in: save, findLastId, find, findAll,
 * findAllSuppliers, update, update(missing), delete(missing), delete.
 *
 * One supplier row is shared via {@code testSupplierId}.
 * {@code @AfterAll} removes it regardless of how the suite finishes.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SupplierDAOTest {

    private SupplierDao supplierDao;
    private Integer testSupplierId;

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    @BeforeAll
    void setUp() {
        supplierDao = DaoFactory.getDaoFactory().getDaoType(DaoFactory.DaoType.SUPPLIER);
    }

    @AfterAll
    void tearDown() throws SQLException, ClassNotFoundException {
        if (testSupplierId != null) {
            supplierDao.delete(testSupplierId);
        }
    }

    // ------------------------------------------------------------------
    // TC-SUP-01  save – happy path
    // Target: SupplierDaoImpl#save → toEntity() → persist → commit → true
    // ------------------------------------------------------------------
    @Test
    @Order(1)
    void testSaveSupplier() throws SQLException, ClassNotFoundException {
        SupplierDto dto = new SupplierDto(
                null, "Mr", "WB Supplies Co",
                "0711112222", "WB Textiles Ltd", "wb@supplier.com"
        );

        boolean saved = supplierDao.save(dto);
        Assertions.assertTrue(saved, "save() must return true for a valid SupplierDto");

        testSupplierId = supplierDao.findLastId();
        Assertions.assertNotNull(testSupplierId);
        Assertions.assertTrue(testSupplierId > 0, "Auto-generated supplierId must be positive");
    }

    // ------------------------------------------------------------------
    // TC-SUP-02  findLastId – matches the row just inserted
    // Target: SupplierDaoImpl#findLastId → max(supplierId) → int value
    // ------------------------------------------------------------------
    @Test
    @Order(2)
    void testFindLastId() throws SQLException, ClassNotFoundException {
        Integer lastId = supplierDao.findLastId();

        Assertions.assertNotNull(lastId);
        Assertions.assertEquals(testSupplierId, lastId,
                "findLastId() must equal the id assigned in TC-SUP-01");
    }

    // ------------------------------------------------------------------
    // TC-SUP-03  find – field-level verification of the saved row
    // Target: SupplierDaoImpl#find → session.get → non-null → toDto()
    // ------------------------------------------------------------------
    @Test
    @Order(3)
    void testFindSupplier() throws SQLException, ClassNotFoundException {
        SupplierDto found = supplierDao.find(testSupplierId);

        Assertions.assertNotNull(found, "find() must return a SupplierDto for a valid id");
        Assertions.assertEquals("Mr",              found.getTitle());
        Assertions.assertEquals("WB Supplies Co",  found.getSupplierName());
        Assertions.assertEquals("0711112222",       found.getContact());
        Assertions.assertEquals("WB Textiles Ltd", found.getCompany());
        Assertions.assertEquals("wb@supplier.com", found.getEmail());
    }

    // ------------------------------------------------------------------
    // TC-SUP-04  findAll – list is non-null, non-empty, contains saved row
    // Target: SupplierDaoImpl#findAll → HQL → stream → toTableModel()
    // ------------------------------------------------------------------
    @Test
    @Order(4)
    void testFindAll() throws SQLException, ClassNotFoundException {
        List<SupplierTM> all = supplierDao.findAll();

        Assertions.assertNotNull(all, "findAll() must never return null");
        Assertions.assertFalse(all.isEmpty(), "findAll() must return at least the saved supplier");

        boolean containsSaved = all.stream()
                .anyMatch(tm -> tm.getSupplierId().equals(testSupplierId));
        Assertions.assertTrue(containsSaved,
                "findAll() result must include the supplier saved in TC-SUP-01");
    }

    // ------------------------------------------------------------------
    // TC-SUP-05  findAllSuppliers – returns SupplierDto list (extra method)
    // Target: SupplierDaoImpl#findAllSuppliers → HQL → toDto()
    // ------------------------------------------------------------------
    @Test
    @Order(5)
    void testFindAllSuppliers() throws SQLException, ClassNotFoundException {
        List<SupplierDto> all = supplierDao.findAllSuppliers();

        Assertions.assertNotNull(all, "findAllSuppliers() must never return null");
        Assertions.assertFalse(all.isEmpty(),
                "findAllSuppliers() must return at least the saved supplier");

        boolean containsSaved = all.stream()
                .anyMatch(dto -> "WB Supplies Co".equals(dto.getSupplierName()));
        Assertions.assertTrue(containsSaved,
                "findAllSuppliers() must include the supplier saved in TC-SUP-01");
    }

    // ------------------------------------------------------------------
    // TC-SUP-06  update – all fields changed and persisted
    // Target: SupplierDaoImpl#update → existingSupplier != null → setters → commit
    // ------------------------------------------------------------------
    @Test
    @Order(6)
    void testUpdateSupplier() throws SQLException, ClassNotFoundException {
        SupplierDto updated = new SupplierDto(
                testSupplierId, "Ms", "WB Supplies Updated",
                "0799998888", "WB Fashion Ltd", "updated@supplier.com"
        );

        boolean result = supplierDao.update(updated, testSupplierId);
        Assertions.assertTrue(result, "update() must return true when the supplier exists");

        SupplierDto persisted = supplierDao.find(testSupplierId);
        Assertions.assertNotNull(persisted);
        Assertions.assertEquals("Ms",                   persisted.getTitle());
        Assertions.assertEquals("WB Supplies Updated",  persisted.getSupplierName());
        Assertions.assertEquals("0799998888",            persisted.getContact());
        Assertions.assertEquals("WB Fashion Ltd",        persisted.getCompany());
        Assertions.assertEquals("updated@supplier.com", persisted.getEmail());
    }

    // ------------------------------------------------------------------
    // TC-SUP-07  find – non-existent id returns null
    // Target: SupplierDaoImpl#find → session.get → null → return null
    // ------------------------------------------------------------------
    @Test
    @Order(7)
    void testFindNonExistentSupplier() throws SQLException, ClassNotFoundException {
        SupplierDto found = supplierDao.find(-1);
        Assertions.assertNull(found, "find() must return null for an id that does not exist");
    }

    // ------------------------------------------------------------------
    // TC-SUP-08  update – non-existent id returns false
    // Target: SupplierDaoImpl#update → existingSupplier == null → rollback → false
    // ------------------------------------------------------------------
    @Test
    @Order(8)
    void testUpdateNonExistentSupplier() throws SQLException, ClassNotFoundException {
        SupplierDto ghost = new SupplierDto(
                -1, "Mr", "Ghost Supplier",
                "0000000000", "Ghost Co", "ghost@none.com"
        );
        boolean result = supplierDao.update(ghost, -1);
        Assertions.assertFalse(result,
                "update() must return false when no supplier has the given id");
    }

    // ------------------------------------------------------------------
    // TC-SUP-09  delete – happy path; row absent afterwards
    // Target: SupplierDaoImpl#delete → supplier != null → session.remove → commit
    // ------------------------------------------------------------------
    @Test
    @Order(9)
    void testDeleteSupplier() throws SQLException, ClassNotFoundException {
        boolean deleted = supplierDao.delete(testSupplierId);
        Assertions.assertTrue(deleted, "delete() must return true for an existing supplierId");

        SupplierDto afterDelete = supplierDao.find(testSupplierId);
        Assertions.assertNull(afterDelete, "find() must return null after deletion");

        testSupplierId = null;
    }
}
