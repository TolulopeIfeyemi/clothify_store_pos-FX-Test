package repository.custom;

import dto.SupplierDto;
import dto.tm.SupplierTM;
import repository.CrudDao;

import java.sql.SQLException;
import java.util.List;

public interface SupplierDao extends CrudDao<SupplierDto, Integer> {
    List<SupplierTM> findAll() throws SQLException, ClassNotFoundException;
    List<SupplierDto> findAllSuppliers() throws SQLException, ClassNotFoundException;
}

