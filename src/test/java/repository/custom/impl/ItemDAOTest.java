package repository.custom.impl;

import dto.ItemDto;
import dto.tm.ItemTM;
import org.junit.jupiter.api.*;
import repository.DaoFactory;
import repository.custom.ItemDao;

import java.sql.SQLException;
import java.util.List;

/**
 * Whitebox JUnit integration tests for ItemDaoImpl.
 *
 * Execution order: save → findLastId → find → findAll → update →
 *                  find(missing) → update(missing) → delete
 *
 * One item row is shared via {@code testItemId}.
 * {@code @AfterAll} removes it regardless of how the suite ends.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ItemDAOTest {

    private ItemDao itemDao;
    private Integer testItemId;

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    @BeforeAll
    void setUp() {
        itemDao = DaoFactory.getDaoFactory().getDaoType(DaoFactory.DaoType.ITEM);
    }

    @AfterAll
    void tearDown() throws SQLException, ClassNotFoundException {
        if (testItemId != null) {
            itemDao.delete(testItemId);
        }
    }

    // ------------------------------------------------------------------
    // TC-ITM-01  save – happy path
    // Target: ItemDaoImpl#save → persist → commit → true
    // ------------------------------------------------------------------
    @Test
    @Order(1)
    void testSaveItem() throws SQLException, ClassNotFoundException {
        ItemDto dto = new ItemDto(
                "ITEM-WB-001", "Test Shirt", 50,
                29.99, 15.00,
                "Shirt", "M", "SUP-001",
                null, null, null, null, null
        );

        boolean saved = itemDao.save(dto);
        Assertions.assertTrue(saved, "save() must return true for a valid ItemDto");

        testItemId = itemDao.findLastId();
        Assertions.assertNotNull(testItemId);
        Assertions.assertTrue(testItemId > 0, "Auto-generated id must be positive");
    }

    // ------------------------------------------------------------------
    // TC-ITM-02  findLastId – matches the row just inserted
    // Target: ItemDaoImpl#findLastId → max(id) → int value
    // ------------------------------------------------------------------
    @Test
    @Order(2)
    void testFindLastId() throws SQLException, ClassNotFoundException {
        Integer lastId = itemDao.findLastId();

        Assertions.assertNotNull(lastId);
        Assertions.assertEquals(testItemId, lastId,
                "findLastId() must equal the id saved in TC-ITM-01");
    }

    // ------------------------------------------------------------------
    // TC-ITM-03  find – field-level verification
    // Target: ItemDaoImpl#find → session.get → non-null → toDto()
    // ------------------------------------------------------------------
    @Test
    @Order(3)
    void testFindItem() throws SQLException, ClassNotFoundException {
        ItemDto found = itemDao.find(testItemId);

        Assertions.assertNotNull(found, "find() must return an ItemDto for a valid id");
        Assertions.assertEquals("ITEM-WB-001", found.getItemCode());
        Assertions.assertEquals("Test Shirt",  found.getDescription());
        Assertions.assertEquals(50,            found.getQuantity());
        Assertions.assertEquals(29.99,         found.getSellingPrice(), 0.001);
        Assertions.assertEquals(15.00,         found.getBuyingPrice(),  0.001);
        Assertions.assertEquals("Shirt",       found.getType());
        Assertions.assertEquals("M",           found.getSize());
        Assertions.assertEquals("SUP-001",     found.getSupplierId());
    }

    // ------------------------------------------------------------------
    // TC-ITM-04  findAll – list non-null, non-empty, contains saved row
    // Target: ItemDaoImpl#findAll → HQL → stream → toTableModel()
    // ------------------------------------------------------------------
    @Test
    @Order(4)
    void testFindAll() throws SQLException, ClassNotFoundException {
        List<ItemTM> all = itemDao.findAll();

        Assertions.assertNotNull(all, "findAll() must never return null");
        Assertions.assertFalse(all.isEmpty(), "findAll() must return at least the saved item");

        boolean containsSaved = all.stream()
                .anyMatch(tm -> tm.getId().equals(testItemId));
        Assertions.assertTrue(containsSaved,
                "findAll() must include the item saved in TC-ITM-01");
    }

    // ------------------------------------------------------------------
    // TC-ITM-05  update – all fields changed and persisted
    // Target: ItemDaoImpl#update → existingItem != null → setters → commit
    // ------------------------------------------------------------------
    @Test
    @Order(5)
    void testUpdateItem() throws SQLException, ClassNotFoundException {
        ItemDto updated = new ItemDto(
                "ITEM-WB-001-UPD", "Updated Shirt", 75,
                34.99, 18.00,
                "Polo", "L", "SUP-002",
                null, null, null, null, null
        );

        boolean result = itemDao.update(updated, testItemId);
        Assertions.assertTrue(result, "update() must return true when the item exists");

        ItemDto persisted = itemDao.find(testItemId);
        Assertions.assertNotNull(persisted);
        Assertions.assertEquals("ITEM-WB-001-UPD", persisted.getItemCode());
        Assertions.assertEquals("Updated Shirt",   persisted.getDescription());
        Assertions.assertEquals(75,                persisted.getQuantity());
        Assertions.assertEquals(34.99,             persisted.getSellingPrice(), 0.001);
        Assertions.assertEquals("Polo",            persisted.getType());
        Assertions.assertEquals("L",               persisted.getSize());
        Assertions.assertEquals("SUP-002",         persisted.getSupplierId());
    }

    // ------------------------------------------------------------------
    // TC-ITM-06  find – non-existent id returns null
    // Target: ItemDaoImpl#find → session.get → null → return null
    // ------------------------------------------------------------------
    @Test
    @Order(6)
    void testFindNonExistentItem() throws SQLException, ClassNotFoundException {
        ItemDto found = itemDao.find(-1);
        Assertions.assertNull(found, "find() must return null for a non-existent id");
    }

    // ------------------------------------------------------------------
    // TC-ITM-07  update – non-existent id returns false
    // Target: ItemDaoImpl#update → existingItem == null → rollback → false
    // ------------------------------------------------------------------
    @Test
    @Order(7)
    void testUpdateNonExistentItem() throws SQLException, ClassNotFoundException {
        ItemDto ghost = new ItemDto(
                "GHOST", "Ghost Item", 0,
                0.0, 0.0, "N/A", "N/A", "N/A",
                null, null, null, null, null
        );
        boolean result = itemDao.update(ghost, -1);
        Assertions.assertFalse(result,
                "update() must return false when no item has the given id");
    }

    // ------------------------------------------------------------------
    // TC-ITM-08  delete – happy path; row absent afterwards
    // Target: ItemDaoImpl#delete → item != null → session.remove → commit
    // ------------------------------------------------------------------
    @Test
    @Order(8)
    void testDeleteItem() throws SQLException, ClassNotFoundException {
        boolean deleted = itemDao.delete(testItemId);
        Assertions.assertTrue(deleted, "delete() must return true for an existing id");

        ItemDto afterDelete = itemDao.find(testItemId);
        Assertions.assertNull(afterDelete, "find() must return null after deletion");

        testItemId = null;
    }
}
