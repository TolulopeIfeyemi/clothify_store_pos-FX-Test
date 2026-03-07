package repository.custom.impl;

import dto.ItemDto;
import dto.tm.ItemTM;
import entity.Item;
import org.hibernate.Session;
import org.hibernate.Transaction;
import repository.custom.ItemDao;
import utill.HibernateUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

public class ItemDaoImpl implements ItemDao {
    @Override
    public boolean save(ItemDto dto) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            session.persist(toEntity(dto));
            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to save item.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public boolean update(ItemDto dto, Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            Item existingItem = session.get(Item.class, id);
            if (existingItem == null) {
                transaction.rollback();
                return false;
            }

            existingItem.setItemCode(dto.getItemCode());
            existingItem.setDescription(dto.getDescription());
            existingItem.setQuantity(dto.getQuantity());
            existingItem.setSellingPrice(dto.getSellingPrice());
            existingItem.setBuyingPrice(dto.getBuyingPrice());
            existingItem.setType(dto.getType());
            existingItem.setSize(dto.getSize());
            existingItem.setSupplierId(dto.getSupplierId());
            existingItem.setImagePath1(dto.getImagePath1());
            existingItem.setImagePath2(dto.getImagePath2());
            existingItem.setImagePath3(dto.getImagePath3());
            existingItem.setImagePath4(dto.getImagePath4());
            existingItem.setImagePath5(dto.getImagePath5());

            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to update item with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public boolean delete(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            Item item = session.get(Item.class, id);
            if (item == null) {
                transaction.rollback();
                return false;
            }

            session.remove(item);
            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to delete item with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public List<ItemTM> findAll() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            return session.createQuery("from Item order by id desc", Item.class)
                    .getResultList()
                    .stream()
                    .map(this::toTableModel)
                    .collect(Collectors.toList());
        } catch (Exception exception) {
            throw new SQLException("Failed to load items.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public Integer findLastId() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            Integer lastId = session.createQuery("select max(id) from Item", Integer.class).uniqueResult();
            return lastId == null ? 0 : lastId;
        } catch (Exception exception) {
            throw new SQLException("Failed to find the last item id.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public ItemDto find(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            Item item = session.get(Item.class, id);
            return item == null ? null : toDto(item);
        } catch (Exception exception) {
            throw new SQLException("Failed to find item with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    private Item toEntity(ItemDto dto) {
        Item item = new Item();
        item.setItemCode(dto.getItemCode());
        item.setDescription(dto.getDescription());
        item.setQuantity(dto.getQuantity());
        item.setSellingPrice(dto.getSellingPrice());
        item.setBuyingPrice(dto.getBuyingPrice());
        item.setType(dto.getType());
        item.setSize(dto.getSize());
        item.setSupplierId(dto.getSupplierId());
        item.setImagePath1(dto.getImagePath1());
        item.setImagePath2(dto.getImagePath2());
        item.setImagePath3(dto.getImagePath3());
        item.setImagePath4(dto.getImagePath4());
        item.setImagePath5(dto.getImagePath5());
        return item;
    }

    private ItemDto toDto(Item entity) {
        return new ItemDto(
                entity.getItemCode(),
                entity.getDescription(),
                entity.getQuantity(),
                entity.getSellingPrice(),
                entity.getBuyingPrice(),
                entity.getType(),
                entity.getSize(),
                entity.getSupplierId(),
                entity.getImagePath1(),
                entity.getImagePath2(),
                entity.getImagePath3(),
                entity.getImagePath4(),
                entity.getImagePath5()
        );
    }

    private ItemTM toTableModel(Item entity) {
        return new ItemTM(
                entity.getId(),
                entity.getItemCode(),
                entity.getDescription(),
                entity.getQuantity(),
                entity.getSellingPrice(),
                entity.getBuyingPrice(),
                entity.getType(),
                entity.getSize(),
                entity.getSupplierId(),
                entity.getImagePath1(),
                entity.getImagePath2(),
                entity.getImagePath3(),
                entity.getImagePath4(),
                entity.getImagePath5()
        );
    }

    private void rollback(Transaction transaction) {
        if (transaction != null && transaction.isActive()) {
            transaction.rollback();
        }
    }
}
