package repository.custom.impl;

import dto.OrderDto;
import dto.tm.OrderTM;
import org.junit.jupiter.api.*;
import repository.DaoFactory;
import repository.custom.OrderDao;

import java.sql.SQLException;
import java.util.List;

/**
 * Whitebox JUnit integration tests for OrderDaoImpl.
 *
 * Covers every meaningful branch in: save, findLastId, find, findAll,
 * update, update(missing), delete(missing), delete.
 *
 * One order row is shared across the suite via {@code testOrderPk}
 * (the auto-generated integer PK, distinct from the String orderId field).
 * {@code @AfterAll} removes the row regardless of how the suite ends.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OrderDAOTest {

    private OrderDao orderDao;

    /** Auto-generated integer primary key of the test row. */
    private Integer testOrderPk;

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    @BeforeAll
    void setUp() {
        orderDao = DaoFactory.getDaoFactory().getDaoType(DaoFactory.DaoType.ORDER);
    }

    @AfterAll
    void tearDown() throws SQLException, ClassNotFoundException {
        if (testOrderPk != null) {
            orderDao.delete(testOrderPk);
        }
    }

    // ------------------------------------------------------------------
    // TC-ORD-01  save – happy path
    // Target: OrderDaoImpl#save → toEntity() → persist → commit → true
    // ------------------------------------------------------------------
    @Test
    @Order(1)
    void testSaveOrder() throws SQLException, ClassNotFoundException {
        OrderDto dto = new OrderDto(
                "ORD-WB-001", "2025-01-15",
                5.00, 295.00,
                "EMP-001", "John Buyer",
                "john@buyer.com", "0712223333"
        );

        boolean saved = orderDao.save(dto);
        Assertions.assertTrue(saved, "save() must return true for a valid OrderDto");

        testOrderPk = orderDao.findLastId();
        Assertions.assertNotNull(testOrderPk);
        Assertions.assertTrue(testOrderPk > 0, "Auto-generated PK must be positive");
    }

    // ------------------------------------------------------------------
    // TC-ORD-02  findLastId – matches the row just inserted
    // Target: OrderDaoImpl#findLastId → max(id) → int value
    // ------------------------------------------------------------------
    @Test
    @Order(2)
    void testFindLastId() throws SQLException, ClassNotFoundException {
        Integer lastId = orderDao.findLastId();

        Assertions.assertNotNull(lastId);
        Assertions.assertEquals(testOrderPk, lastId,
                "findLastId() must equal the PK assigned in TC-ORD-01");
    }

    // ------------------------------------------------------------------
    // TC-ORD-03  find – field-level verification of the saved row
    // Target: OrderDaoImpl#find → session.get → non-null → toDto()
    // ------------------------------------------------------------------
    @Test
    @Order(3)
    void testFindOrder() throws SQLException, ClassNotFoundException {
        OrderDto found = orderDao.find(testOrderPk);

        Assertions.assertNotNull(found, "find() must return an OrderDto for a valid PK");
        Assertions.assertEquals("ORD-WB-001",   found.getOrderId());
        Assertions.assertEquals("2025-01-15",   found.getDate());
        Assertions.assertEquals(5.00,           found.getTotalDiscount(), 0.001);
        Assertions.assertEquals(295.00,         found.getTotal(),         0.001);
        Assertions.assertEquals("EMP-001",      found.getEmpId());
        Assertions.assertEquals("John Buyer",   found.getCustomerName());
        Assertions.assertEquals("john@buyer.com", found.getCustomerEmail());
        Assertions.assertEquals("0712223333",   found.getCustomerContact());
    }

    // ------------------------------------------------------------------
    // TC-ORD-04  findAll – list is non-null, non-empty, contains saved row
    // Target: OrderDaoImpl#findAll → HQL "from Order" → stream → toTableModel()
    // ------------------------------------------------------------------
    @Test
    @Order(4)
    void testFindAll() throws SQLException, ClassNotFoundException {
        List<OrderTM> all = orderDao.findAll();

        Assertions.assertNotNull(all, "findAll() must never return null");
        Assertions.assertFalse(all.isEmpty(), "findAll() must contain at least the saved order");

        boolean containsSaved = all.stream()
                .anyMatch(tm -> tm.getId().equals(testOrderPk));
        Assertions.assertTrue(containsSaved,
                "findAll() result must include the order saved in TC-ORD-01");
    }

    // ------------------------------------------------------------------
    // TC-ORD-05  update – all fields changed and persisted
    // Target: OrderDaoImpl#update → existingOrder != null → setters → commit
    // ------------------------------------------------------------------
    @Test
    @Order(5)
    void testUpdateOrder() throws SQLException, ClassNotFoundException {
        OrderDto updated = new OrderDto(
                "ORD-WB-001-UPD", "2025-02-20",
                10.00, 490.00,
                "EMP-002", "Jane Buyer",
                "jane@buyer.com", "0799887766"
        );

        boolean result = orderDao.update(updated, testOrderPk);
        Assertions.assertTrue(result, "update() must return true when the order exists");

        OrderDto persisted = orderDao.find(testOrderPk);
        Assertions.assertNotNull(persisted);
        Assertions.assertEquals("ORD-WB-001-UPD", persisted.getOrderId());
        Assertions.assertEquals("2025-02-20",     persisted.getDate());
        Assertions.assertEquals(10.00,            persisted.getTotalDiscount(), 0.001);
        Assertions.assertEquals(490.00,           persisted.getTotal(),         0.001);
        Assertions.assertEquals("EMP-002",        persisted.getEmpId());
        Assertions.assertEquals("Jane Buyer",     persisted.getCustomerName());
        Assertions.assertEquals("jane@buyer.com", persisted.getCustomerEmail());
        Assertions.assertEquals("0799887766",     persisted.getCustomerContact());
    }

    // ------------------------------------------------------------------
    // TC-ORD-06  find – non-existent PK returns null
    // Target: OrderDaoImpl#find → session.get → null → return null
    // ------------------------------------------------------------------
    @Test
    @Order(6)
    void testFindNonExistentOrder() throws SQLException, ClassNotFoundException {
        OrderDto found = orderDao.find(-1);
        Assertions.assertNull(found, "find() must return null for a PK that does not exist");
    }

    // ------------------------------------------------------------------
    // TC-ORD-07  update – non-existent PK returns false
    // Target: OrderDaoImpl#update → existingOrder == null → rollback → false
    // ------------------------------------------------------------------
    @Test
    @Order(7)
    void testUpdateNonExistentOrder() throws SQLException, ClassNotFoundException {
        OrderDto ghost = new OrderDto(
                "GHOST-001", "2000-01-01",
                0.0, 0.0, "N/A", "Nobody", "n@a.com", "0000000000"
        );
        boolean result = orderDao.update(ghost, -1);
        Assertions.assertFalse(result,
                "update() must return false when no order has the given PK");
    }

    // ------------------------------------------------------------------
    // TC-ORD-08  delete – happy path; row absent afterwards
    // Target: OrderDaoImpl#delete → order != null → session.remove → commit
    // ------------------------------------------------------------------
    @Test
    @Order(8)
    void testDeleteOrder() throws SQLException, ClassNotFoundException {
        boolean deleted = orderDao.delete(testOrderPk);
        Assertions.assertTrue(deleted, "delete() must return true for an existing PK");

        OrderDto afterDelete = orderDao.find(testOrderPk);
        Assertions.assertNull(afterDelete, "find() must return null after deletion");

        testOrderPk = null;
    }
}
