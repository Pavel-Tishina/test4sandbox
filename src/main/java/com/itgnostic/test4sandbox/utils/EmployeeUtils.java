package com.itgnostic.test4sandbox.utils;

import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;
import com.itgnostic.test4sandbox.service.EmployeeService;
import com.itgnostic.test4sandbox.service.OperationResult;
import com.itgnostic.test4sandbox.web.api.rest.model.RespEmployeeModel;

import java.util.Objects;
import java.util.Set;

import static com.itgnostic.test4sandbox.common.Const.DT;

public class EmployeeUtils {
    public static String getCreatedDate(EmployeeEntity e) {
        return DT.format(e.getCreated());
    }

    public static boolean someChanges(EmployeeEntity e,
                                      String newFirstName,
                                      String newLastName,
                                      String newPosition,
                                      Long newSupervisor,
                                      Set<Long> newSubs) {

        return !Objects.equals(e.getSupervisor(), newSupervisor)
                || !Objects.equals(e.getFirstName(), newFirstName)
                || !Objects.equals(e.getLastName(), newLastName)
                || !Objects.equals(e.getPosition(), newPosition)
                || !Objects.equals(e.getSubordinates(), newSubs);
    }

    public static EmployeeEntity updateValues(EmployeeEntity e,
                                      String newFirstName,
                                      String newLastName,
                                      String newPosition,
                                      Long newSupervisor,
                                      Set<Long> newSubs) {
        e.setFirstName(newFirstName);
        e.setLastName(newLastName);
        e.setPosition(newPosition);
        e.setSupervisor(newSupervisor);
        e.setSubordinates(newSubs);
        return e;
    }

    public static String getFullName(EmployeeEntity e) {
        return "%s %s (%d)".formatted(e.getFirstName(), e.getLastName(), e.getId());
    }

    public static String getFullName(RespEmployeeModel e) {
        return "%s %s (%s)".formatted(e.firstName(), e.lastName(), e.id());
    }

    public static String getSupervisorFullName(EmployeeEntity e, EmployeeService employeeService) {
        OperationResult supOperationResult = employeeService.get(e.getSupervisor());
        RespEmployeeModel supE = null;

        if (supOperationResult.isSuccess())
            supE = supOperationResult.getResultList().getFirst();

        return supE != null
            ? getFullName(supE)
            : "";
    }

    public static boolean allReqFieldsOk(EmployeeEntity e) {
        return e != null && e.getId() != null && e.getId() > 0
                && TextUtils.isNotBlank(e.getFirstName()) && TextUtils.isNotBlank(e.getLastName())
                && e.getCreated() != null;
    }

    public static boolean allReqFieldsOk(RespEmployeeModel e) {
        return e != null && TextUtils.isNotBlank(e.id())
                && TextUtils.isNotBlank(e.firstName()) && TextUtils.isNotBlank(e.lastName())
                && e.created() != null;
    }

    public static RespEmployeeModel toRespEmployeeModel(EmployeeEntity e, EmployeeService employeeService) {
        return allReqFieldsOk(e)
                ? new RespEmployeeModel(
                    e.getId().toString(),
                    e.getFirstName(),
                    e.getLastName(),
                    getFullName(e),
                    e.getPosition(),
                    getSupervisorFullName(e, employeeService),
                    e.getSupervisor() != null ? e.getSupervisor().toString() : "",
                    DT.format(e.getCreated()))
                : RespEmployeeModel.empty();
    }

    //TODO getting map for UI-elements context

}
