package com.itgnostic.test4sandbox.service;

import com.google.common.base.Strings;
import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;
import com.itgnostic.test4sandbox.errors.DbErrors;
import com.itgnostic.test4sandbox.utils.EmployeeUtils;
import com.itgnostic.test4sandbox.web.api.rest.model.RespEmployeeModel;

import java.util.*;
import java.util.stream.Stream;

import static com.itgnostic.test4sandbox.errors.DbErrors.BAD_RESULT;
import static com.itgnostic.test4sandbox.errors.DbErrors.DB_ERROR;

public class OperationResult {
    private final List<RespEmployeeModel> resultList = new ArrayList<>();
    private final List<String> errorList = new ArrayList<>();

    public OperationResult() {}

    public List<RespEmployeeModel> getResultList() {
        return resultList;
    }

    public List<String> getErrorList() {
        return errorList;
    }

    OperationResult(Object result, EmployeeService employeeService) {
        switch (result) {
            case EmployeeEntity r -> addResult(r, employeeService);
            case List<?> rl when !rl.isEmpty() && rl.getFirst() instanceof EmployeeEntity -> {
                @SuppressWarnings("unchecked")
                List<EmployeeEntity> entities = (List<EmployeeEntity>) rl;
                addResult(entities, employeeService);
            }
            case null -> addError(BAD_RESULT);
            default -> {
            }
        }
    }

    public void addResult(EmployeeEntity result, EmployeeService employeeService) {
        if (result != null)
            resultList.add(EmployeeUtils.toRespEmployeeModel(result, employeeService));
        else
            addError(BAD_RESULT);
    }

    public void addResult(Collection<EmployeeEntity> result, EmployeeService employeeService) {
        if (result != null)
            result.forEach(e -> addResult(e, employeeService));
        else
            addError();
    }

    public void addResult(Boolean result) {
        if (result == null || !result)
            addError();
    }

    public void addError() {
        addError(DB_ERROR);
    }
    public void addError(String error) {
        errorList.add(error);
    }

    public void addError(DbErrors error) {
        errorList.add(error.getErrorText());
    }

    public boolean hasErrors() {
        return !errorList.isEmpty();
    }

    public boolean isSuccess() {
        return !resultList.isEmpty() || errorList.isEmpty();
    }

    public String getErrorDetails() {
        return hasErrors()
                ? "Result has " + errorList.size() + " errors: " + String.join("\n\t", errorList)
                : "No errors";
    }

    public List<Map<String, Object>> getResultsAsList() {
        return resultList.stream()
                .filter(EmployeeUtils::allReqFieldsOk)
                .flatMap(e -> {
                    Map<String, Object> map = Map.of(
                            "id", e.id(),
                            "firstName", e.firstName(),
                            "lastName", e.lastName(),
                            "fullName", e.fullName(),
                            "position", Strings.nullToEmpty(e.position()),
                            "supervisor", e.supervisorId(),
                            "supervisorFullName", e.supervisorFullName(),
                            "created", e.created()
                    );
                    return Stream.of(map);
                })
                .toList();
    }

}
