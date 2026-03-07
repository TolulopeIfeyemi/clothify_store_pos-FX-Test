package repository.custom.impl;

import dto.OrderDetailDto;
import dto.tm.OrderDetailTM;
import entity.OrderDetail;
import org.hibernate.Session;
import org.hibernate.Transaction;
import repository.custom.OrderDetailDao;
import utill.HibernateUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

public class OrderDetailDaoImpl implements OrderDetailDao {
    @Override
    public boolean save(OrderDetailDto dto) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            session.persist(toEntity(dto));
            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to save order detail.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public boolean update(OrderDetailDto dto, Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            OrderDetail existingOrderDetail = session.get(OrderDetail.class, id);
            if (existingOrderDetail == null) {
                transaction.rollback();
                return false;
            }

            existingOrderDetail.setOrderId(dto.getOrderId());
            existingOrderDetail.setItemCode(dto.getItemCode());
            existingOrderDetail.setQty(dto.getQty());
            existingOrderDetail.setUnitPrice(dto.getUnitPrice());
            existingOrderDetail.setTotalProfit(dto.getTotalProfit());
            existingOrderDetail.setDiscount(dto.getDiscount());

            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to update order detail with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public boolean delete(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            OrderDetail existingOrderDetail = session.get(OrderDetail.class, id);
            if (existingOrderDetail == null) {
                transaction.rollback();
                return false;
            }

            session.remove(existingOrderDetail);
            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to delete order detail with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public List<OrderDetailTM> findAll() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            return session.createQuery("from OrderDetail order by id desc", OrderDetail.class)
                    .getResultList()
                    .stream()
                    .map(this::toTableModel)
                    .collect(Collectors.toList());
        } catch (Exception exception) {
            throw new SQLException("Failed to load order details.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public Integer findLastId() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            Integer lastId = session.createQuery("select max(id) from OrderDetail", Integer.class).uniqueResult();
            return lastId == null ? 0 : lastId;
        } catch (Exception exception) {
            throw new SQLException("Failed to find the last order detail id.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public OrderDetailDto find(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            OrderDetail orderDetail = session.get(OrderDetail.class, id);
            return orderDetail == null ? null : toDto(orderDetail);
        } catch (Exception exception) {
            throw new SQLException("Failed to find order detail with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    private OrderDetail toEntity(OrderDetailDto dto) {
        OrderDetail orderDetail = new OrderDetail();
        orderDetail.setOrderId(dto.getOrderId());
        orderDetail.setItemCode(dto.getItemCode());
        orderDetail.setQty(dto.getQty());
        orderDetail.setUnitPrice(dto.getUnitPrice());
        orderDetail.setTotalProfit(dto.getTotalProfit());
        orderDetail.setDiscount(dto.getDiscount());
        return orderDetail;
    }

    private OrderDetailDto toDto(OrderDetail entity) {
        return new OrderDetailDto(
                entity.getOrderId(),
                entity.getItemCode(),
                entity.getQty(),
                entity.getUnitPrice(),
                entity.getTotalProfit(),
                entity.getDiscount()
        );
    }

    private OrderDetailTM toTableModel(OrderDetail entity) {
        return new OrderDetailTM(
                entity.getId(),
                entity.getOrderId(),
                entity.getItemCode(),
                entity.getQty(),
                entity.getUnitPrice(),
                entity.getTotalProfit(),
                entity.getDiscount()
        );
    }

    private void rollback(Transaction transaction) {
        if (transaction != null && transaction.isActive()) {
            transaction.rollback();
        }
    }
}
