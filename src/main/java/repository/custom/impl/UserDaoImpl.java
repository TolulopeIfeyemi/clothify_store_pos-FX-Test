package repository.custom.impl;

import entity.User;
import org.hibernate.Session;
import org.hibernate.Transaction;
import repository.custom.UserDao;
import utill.HibernateUtil;

import java.sql.SQLException;
import java.util.List;

public class UserDaoImpl implements UserDao {

    @Override
    public boolean save(User user) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = null;
        try {
            transaction = session.beginTransaction();
            session.persist(user);
            transaction.commit();
            return true;
        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    @Override
    public boolean update(User user, Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = null;
        try {
            transaction = session.beginTransaction();
            User existingUser = session.get(User.class, id);
            if (existingUser != null) {
                existingUser.setUser_name(user.getUser_name());
                existingUser.setEmail(user.getEmail());
                existingUser.setPassword(user.getPassword());
                existingUser.setUser_type(user.getUser_type());
                // managed entity — dirty checking flushes changes on commit
                transaction.commit();
                return true;
            }
            return false;
        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    @Override
    public boolean delete(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = null;
        try {
            transaction = session.beginTransaction();
            User user = session.get(User.class, id);
            if (user != null) {
                session.remove(user);
                transaction.commit();
                return true;
            }
            return false;
        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            throw e;
        } finally {
            session.close();
        }
    }

    @Override
    public Integer findLastId() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            List<User> users = session.createQuery(
                    "SELECT u FROM User u ORDER BY u.id DESC", User.class)
                    .setMaxResults(1)
                    .getResultList();
            return users.isEmpty() ? null : users.get(0).getId();
        } finally {
            session.close();
        }
    }

    @Override
    public User find(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            return session.get(User.class, id);
        } finally {
            session.close();
        }
    }
}
