package repository.custom.impl;

import dto.SupplierDto;
import dto.tm.SupplierTM;
import entity.Supplier;
import org.hibernate.Session;
import org.hibernate.Transaction;
import repository.custom.SupplierDao;
import utill.HibernateUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

public class SupplierDaoImpl implements SupplierDao {
    @Override
    public boolean save(SupplierDto dto) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            session.persist(toEntity(dto));
            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to save supplier.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public boolean update(SupplierDto dto, Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            Supplier existingSupplier = session.get(Supplier.class, id);
            if (existingSupplier == null) {
                transaction.rollback();
                return false;
            }

            existingSupplier.setTitle(dto.getTitle());
            existingSupplier.setSupplierName(dto.getSupplierName());
            existingSupplier.setContact(dto.getContact());
            existingSupplier.setCompany(dto.getCompany());
            existingSupplier.setEmail(dto.getEmail());

            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to update supplier with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public boolean delete(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            Supplier supplier = session.get(Supplier.class, id);
            if (supplier == null) {
                transaction.rollback();
                return false;
            }

            session.remove(supplier);
            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to delete supplier with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public Integer findLastId() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            Integer lastId = session.createQuery("select max(supplierId) from Supplier", Integer.class).uniqueResult();
            return lastId == null ? 0 : lastId;
        } catch (Exception exception) {
            throw new SQLException("Failed to find the last supplier id.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public SupplierDto find(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            Supplier supplier = session.get(Supplier.class, id);
            return supplier == null ? null : toDto(supplier);
        } catch (Exception exception) {
            throw new SQLException("Failed to find supplier with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public List<SupplierTM> findAll() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            return session.createQuery("from Supplier order by supplierId desc", Supplier.class)
                    .getResultList()
                    .stream()
                    .map(this::toTableModel)
                    .collect(Collectors.toList());
        } catch (Exception exception) {
            throw new SQLException("Failed to load suppliers.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public List<SupplierDto> findAllSuppliers() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            return session.createQuery("from Supplier order by supplierId", Supplier.class)
                    .getResultList()
                    .stream()
                    .map(this::toDto)
                    .collect(Collectors.toList());
        } catch (Exception exception) {
            throw new SQLException("Failed to load suppliers.", exception);
        } finally {
            session.close();
        }
    }

    private Supplier toEntity(SupplierDto dto) {
        Supplier supplier = new Supplier();
        supplier.setTitle(dto.getTitle());
        supplier.setSupplierName(dto.getSupplierName());
        supplier.setContact(dto.getContact());
        supplier.setCompany(dto.getCompany());
        supplier.setEmail(dto.getEmail());
        return supplier;
    }

    private SupplierDto toDto(Supplier entity) {
        return new SupplierDto(
                entity.getSupplierId(),
                entity.getTitle(),
                entity.getSupplierName(),
                entity.getContact(),
                entity.getCompany(),
                entity.getEmail()
        );
    }

    private SupplierTM toTableModel(Supplier entity) {
        return new SupplierTM(
                entity.getSupplierId(),
                entity.getTitle(),
                entity.getSupplierName(),
                entity.getCompany(),
                entity.getContact(),
                entity.getEmail()
        );
    }

    private void rollback(Transaction transaction) {
        if (transaction != null && transaction.isActive()) {
            transaction.rollback();
        }
    }
}

