package repository.custom.impl;

import dto.EmployeeDto;
import dto.tm.EmployeeTM;
import entity.Employee;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.hibernate.Session;
import org.hibernate.Transaction;
import repository.custom.EmployeeDao;
import utill.HibernateUtil;

import java.sql.SQLException;
import java.util.List;

public class EmployeeDaoImpl implements EmployeeDao {
    @Override
    public boolean save(EmployeeDto employee) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            session.persist(toEntity(employee));
            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to save employee.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public boolean update(EmployeeDto employee, Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            Employee existingEmployee = session.get(Employee.class, id);
            if (existingEmployee == null) {
                transaction.rollback();
                return false;
            }

            existingEmployee.setTitle(employee.getTitle());
            existingEmployee.setName(employee.getName());
            existingEmployee.setNic(employee.getNic());
            existingEmployee.setDob(employee.getDob());
            existingEmployee.setAddress(employee.getAddress());
            existingEmployee.setContact(employee.getContact());
            existingEmployee.setBankAccountNo(employee.getBankAccountNo());
            existingEmployee.setBankBranch(employee.getBankBranch());

            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to update employee with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public boolean delete(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        Transaction transaction = session.beginTransaction();
        try {
            Employee employee = session.get(Employee.class, id);
            if (employee == null) {
                transaction.rollback();
                return false;
            }

            session.remove(employee);
            transaction.commit();
            return true;
        } catch (Exception exception) {
            rollback(transaction);
            throw new SQLException("Failed to delete employee with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public ObservableList<EmployeeTM> findAll() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            List<Employee> employeeList = session.createQuery("from Employee order by empId desc", Employee.class).getResultList();
            ObservableList<EmployeeTM> list = FXCollections.observableArrayList();
            employeeList.forEach(employee -> list.add(toTableModel(employee)));
            return list;
        } catch (Exception exception) {
            throw new SQLException("Failed to load employees.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public Integer findLastId() throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            Integer lastId = session.createQuery("select max(empId) from Employee", Integer.class).uniqueResult();
            return lastId == null ? 0 : lastId;
        } catch (Exception exception) {
            throw new SQLException("Failed to find the last employee id.", exception);
        } finally {
            session.close();
        }
    }

    @Override
    public EmployeeDto find(Integer id) throws SQLException, ClassNotFoundException {
        Session session = HibernateUtil.getSession();
        try {
            Employee employee = session.get(Employee.class, id);
            return employee == null ? null : toDto(employee);
        } catch (Exception exception) {
            throw new SQLException("Failed to find employee with id " + id + ".", exception);
        } finally {
            session.close();
        }
    }

    private Employee toEntity(EmployeeDto dto) {
        Employee employee = new Employee();
        employee.setTitle(dto.getTitle());
        employee.setName(dto.getName());
        employee.setNic(dto.getNic());
        employee.setDob(dto.getDob());
        employee.setAddress(dto.getAddress());
        employee.setContact(dto.getContact());
        employee.setBankAccountNo(dto.getBankAccountNo());
        employee.setBankBranch(dto.getBankBranch());
        return employee;
    }

    private EmployeeDto toDto(Employee entity) {
        return new EmployeeDto(
                entity.getName(),
                entity.getTitle(),
                entity.getNic(),
                entity.getAddress(),
                entity.getDob(),
                entity.getContact(),
                entity.getBankAccountNo(),
                entity.getBankBranch()
        );
    }

    private EmployeeTM toTableModel(Employee entity) {
        return new EmployeeTM(
                entity.getEmpId(),
                entity.getTitle(),
                entity.getName(),
                entity.getNic(),
                entity.getDob(),
                entity.getBankAccountNo(),
                entity.getBankBranch(),
                entity.getContact(),
                entity.getAddress()
        );
    }

    private void rollback(Transaction transaction) {
        if (transaction != null && transaction.isActive()) {
            transaction.rollback();
        }
    }
}
