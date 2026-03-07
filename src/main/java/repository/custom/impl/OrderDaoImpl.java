package repository.custom.impl;

import dto.OrderDto;
import dto.tm.OrderTM;
import entity.Order;
import org.hibernate.Session;
import org.hibernate.Transaction;
import repository.custom.OrderDao;
import utill.HibernateUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

public class OrderDaoImpl implements OrderDao {
    @Override
    public boolean save(OrderDto dto) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            session.persist(toEntity(dto));
            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to save order.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public boolean update(OrderDto dto, Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            Order existingOrder = session.get(Order.class, id);
            if (existingOrder == null) {
                transaction.rollback();
                return false;
            }

            existingOrder.setOrderId(dto.getOrderId());
            existingOrder.setDate(dto.getDate());
            existingOrder.setTotalDiscount(dto.getTotalDiscount());
            existingOrder.setTotal(dto.getTotal());
            existingOrder.setEmpId(dto.getEmpId());
            existingOrder.setCustomerName(dto.getCustomerName());
            existingOrder.setCustomerEmail(dto.getCustomerEmail());
            existingOrder.setCustomerContact(dto.getCustomerContact());

            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to update order with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public boolean delete(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            Order order = session.get(Order.class, id);
            if (order == null) {
                transaction.rollback();
                return false;
            }

            session.remove(order);
            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to delete order with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public List<OrderTM> findAll() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            return session.createQuery("from Order order by id desc", Order.class)
                    .getResultList()
                    .stream()
                    .map(this::toTableModel)
                    .collect(Collectors.toList());
        } catch (Exception exception) {
            throw new SQLException("Failed to load orders.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public Integer findLastId() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            Integer lastId = session.createQuery("select max(id) from Order", Integer.class).uniqueResult();
            return lastId == null ? 0 : lastId;
        } catch (Exception exception) {
            throw new SQLException("Failed to find the last order id.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public OrderDto find(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            Order order = session.get(Order.class, id);
            return order == null ? null : toDto(order);
        } catch (Exception exception) {
            throw new SQLException("Failed to find order with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    private Order toEntity(OrderDto dto) {
        Order order = new Order();
        order.setOrderId(dto.getOrderId());
        order.setDate(dto.getDate());
        order.setTotalDiscount(dto.getTotalDiscount());
        order.setTotal(dto.getTotal());
        order.setEmpId(dto.getEmpId());
        order.setCustomerName(dto.getCustomerName());
        order.setCustomerEmail(dto.getCustomerEmail());
        order.setCustomerContact(dto.getCustomerContact());
        return order;
    }

    private OrderDto toDto(Order entity) {
        return new OrderDto(
                entity.getOrderId(),
                entity.getDate(),
                entity.getTotalDiscount(),
                entity.getTotal(),
                entity.getEmpId(),
                entity.getCustomerName(),
                entity.getCustomerEmail(),
                entity.getCustomerContact()
        );
    }

    private OrderTM toTableModel(Order entity) {
        return new OrderTM(
                entity.getId(),
                entity.getOrderId(),
                entity.getDate(),
                entity.getTotalDiscount(),
                entity.getTotal(),
                entity.getEmpId(),
                entity.getCustomerName(),
                entity.getCustomerEmail(),
                entity.getCustomerContact()
        );
    }

    private void rollback(Transaction transaction) {
        if (transaction != null && transaction.isActive()) {
            transaction.rollback();
        }
    }
}
