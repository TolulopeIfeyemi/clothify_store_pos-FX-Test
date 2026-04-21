package repository;

import repository.custom.impl.EmployeeDaoImpl;
import repository.custom.impl.ItemDaoImpl;
import repository.custom.impl.OrderDaoImpl;
import repository.custom.impl.OrderDetailDaoImpl;
import repository.custom.impl.SupplierDaoImpl;
import repository.custom.impl.UserDaoImpl;

public class DaoFactory {
    private static DaoFactory daoFactory;

    private DaoFactory() {
    }

    public static DaoFactory getDaoFactory() {
        if (daoFactory == null) {
            daoFactory = new DaoFactory();
        }
        return daoFactory;
    }

    public enum DaoType {
        ITEM, EMPLOYEE, ORDER, ORDER_DETAIL, SUPPLIER, USER
    }

    @SuppressWarnings("unchecked")
    public <T extends SuperDao> T getDaoType(DaoType type) {
        switch (type) {
            case ITEM:
                return (T) new ItemDaoImpl();
            case EMPLOYEE:
                return (T) new EmployeeDaoImpl();
            case ORDER:
                return (T) new OrderDaoImpl();
            case ORDER_DETAIL:
                return (T) new OrderDetailDaoImpl();
            case SUPPLIER:
                return (T) new SupplierDaoImpl();
            case USER:
                return (T) new UserDaoImpl();
            default:
                return null;
        }
    }
}
