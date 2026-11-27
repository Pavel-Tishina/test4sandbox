package com.itgnostic.test4sandbox.db.dao;

import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;

import java.util.Collection;
import java.util.List;

/** The implementation bean is created in {@code Test4sandboxApplication#employeeDbService}. */
public interface EmployeeDbService {
    Long add(EmployeeEntity e);
    EmployeeEntity get(long id);
    List<EmployeeEntity> get(long page, long limit);
    List<EmployeeEntity> getPossibleSupervisors(Long subId);

    List<EmployeeEntity> getList(Collection<Long> ids);

    EmployeeEntity modify(EmployeeEntity e);

    Boolean del(EmployeeEntity e);

    Long getTotal();

}

