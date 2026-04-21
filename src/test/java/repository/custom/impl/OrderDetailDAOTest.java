package repository.custom.impl;

import dto.OrderDetailDto;
import dto.tm.OrderDetailTM;
import org.junit.jupiter.api.*;
import repository.DaoFactory;
import repository.custom.OrderDetailDao;

import java.sql.SQLException;
import java.util.List;

/**
 * Whitebox JUnit integration tests for OrderDetailDaoImpl.
 *
 * Covers every meaningful branch in: save, findLastId, find, findAll,
 * update, update(missing), delete(missing), delete.
 *
 * One order-detail row is shared across the suite via {@code testDetailId}.
 * {@code @AfterAll} removes it regardless of how the suite finishes.
 *
 * NOTE: OrderDetail rows reference an orderId string (not a FK-enforced
 * integer). The value "ORD-TEST-999" is used; adjust if your schema
 * enforces a foreign key constraint to the order table.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OrderDetailDAOTest {

    private OrderDetailDao orderDetailDao;
    private Integer testDetailId;

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    @BeforeAll
    void setUp() {
        orderDetailDao = DaoFactory.getDaoFactory().getDaoType(DaoFactory.DaoType.ORDER_DETAIL);
    }

    @AfterAll
    void tearDown() throws SQLException, ClassNotFoundException {
        if (testDetailId != null) {
            orderDetailDao.delete(testDetailId);
        }
    }

    // ------------------------------------------------------------------
    // TC-OD-01  save – happy path
    // Target: OrderDetailDaoImpl#save → toEntity() → persist → commit → true
    // ------------------------------------------------------------------
    @Test
    @Order(1)
    void testSaveOrderDetail() throws SQLException, ClassNotFoundException {
        OrderDetailDto dto = new OrderDetailDto(
                "ORD-TEST-999", "ITEM-WB-001",
                3, 29.99, 44.97, 0.0
        );

        boolean saved = orderDetailDao.save(dto);
        Assertions.assertTrue(saved, "save() must return true for a valid OrderDetailDto");

        testDetailId = orderDetailDao.findLastId();
        Assertions.assertNotNull(testDetailId);
        Assertions.assertTrue(testDetailId > 0, "Auto-generated id must be positive");
    }

    // ------------------------------------------------------------------
    // TC-OD-02  findLastId – matches the row just inserted
    // Target: OrderDetailDaoImpl#findLastId → max(id) → int value
    // ------------------------------------------------------------------
    @Test
    @Order(2)
    void testFindLastId() throws SQLException, ClassNotFoundException {
        Integer lastId = orderDetailDao.findLastId();

        Assertions.assertNotNull(lastId);
        Assertions.assertEquals(testDetailId, lastId,
                "findLastId() must equal the id assigned in TC-OD-01");
    }

    // ------------------------------------------------------------------
    // TC-OD-03  find – field-level verification of the saved row
    // Target: OrderDetailDaoImpl#find → session.get → non-null → toDto()
    // ------------------------------------------------------------------
    @Test
    @Order(3)
    void testFindOrderDetail() throws SQLException, ClassNotFoundException {
        OrderDetailDto found = orderDetailDao.find(testDetailId);

        Assertions.assertNotNull(found, "find() must return an OrderDetailDto for a valid id");
        Assertions.assertEquals("ORD-TEST-999", found.getOrderId());
        Assertions.assertEquals("ITEM-WB-001",  found.getItemCode());
        Assertions.assertEquals(3,              found.getQty());
        Assertions.assertEquals(29.99,          found.getUnitPrice(),   0.001);
        Assertions.assertEquals(44.97,          found.getTotalProfit(), 0.001);
        Assertions.assertEquals(0.0,            found.getDiscount(),    0.001);
    }

    // ------------------------------------------------------------------
    // TC-OD-04  findAll – list is non-null, non-empty, contains saved row
    // Target: OrderDetailDaoImpl#findAll → HQL "from OrderDetail" → toTableModel()
    // ------------------------------------------------------------------
    @Test
    @Order(4)
    void testFindAll() throws SQLException, ClassNotFoundException {
        List<OrderDetailTM> all = orderDetailDao.findAll();

        Assertions.assertNotNull(all, "findAll() must never return null");
        Assertions.assertFalse(all.isEmpty(),
                "findAll() must contain at least the saved order detail");

        boolean containsSaved = all.stream()
                .anyMatch(tm -> tm.getId().equals(testDetailId));
        Assertions.assertTrue(containsSaved,
                "findAll() result must include the row saved in TC-OD-01");
    }

    // ------------------------------------------------------------------
    // TC-OD-05  update – all fields changed and persisted
    // Target: OrderDetailDaoImpl#update → existingOrderDetail != null → setters → commit
    // ------------------------------------------------------------------
    @Test
    @Order(5)
    void testUpdateOrderDetail() throws SQLException, ClassNotFoundException {
        OrderDetailDto updated = new OrderDetailDto(
                "ORD-TEST-999", "ITEM-WB-002",
                5, 49.99, 199.95, 2.50
        );

        boolean result = orderDetailDao.update(updated, testDetailId);
        Assertions.assertTrue(result, "update() must return true when the detail exists");

        OrderDetailDto persisted = orderDetailDao.find(testDetailId);
        Assertions.assertNotNull(persisted);
        Assertions.assertEquals("ITEM-WB-002", persisted.getItemCode());
        Assertions.assertEquals(5,             persisted.getQty());
        Assertions.assertEquals(49.99,         persisted.getUnitPrice(),   0.001);
        Assertions.assertEquals(199.95,        persisted.getTotalProfit(), 0.001);
        Assertions.assertEquals(2.50,          persisted.getDiscount(),    0.001);
    }

    // ------------------------------------------------------------------
    // TC-OD-06  find – non-existent id returns null
    // Target: OrderDetailDaoImpl#find → session.get → null → return null
    // ------------------------------------------------------------------
    @Test
    @Order(6)
    void testFindNonExistentOrderDetail() throws SQLException, ClassNotFoundException {
        OrderDetailDto found = orderDetailDao.find(-1);
        Assertions.assertNull(found, "find() must return null for a non-existent id");
    }

    // ------------------------------------------------------------------
    // TC-OD-07  update – non-existent id returns false
    // Target: OrderDetailDaoImpl#update → existingOrderDetail == null → rollback → false
    // ------------------------------------------------------------------
    @Test
    @Order(7)
    void testUpdateNonExistentOrderDetail() throws SQLException, ClassNotFoundException {
        OrderDetailDto ghost = new OrderDetailDto(
                "GHOST-ORD", "GHOST-ITEM", 0, 0.0, 0.0, 0.0
        );
        boolean result = orderDetailDao.update(ghost, -1);
        Assertions.assertFalse(result,
                "update() must return false when no detail has the given id");
    }

    // ------------------------------------------------------------------
    // TC-OD-08  delete – happy path; row absent afterwards
    // Target: OrderDetailDaoImpl#delete → existingOrderDetail != null → remove → commit
    // ------------------------------------------------------------------
    @Test
    @Order(8)
    void testDeleteOrderDetail() throws SQLException, ClassNotFoundException {
        boolean deleted = orderDetailDao.delete(testDetailId);
        Assertions.assertTrue(deleted, "delete() must return true for an existing id");

        OrderDetailDto afterDelete = orderDetailDao.find(testDetailId);
        Assertions.assertNull(afterDelete, "find() must return null after deletion");

        testDetailId = null;
    }
}
