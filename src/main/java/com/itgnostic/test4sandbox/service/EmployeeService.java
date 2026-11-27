package com.itgnostic.test4sandbox.service;

import com.google.common.collect.Sets;
import com.itgnostic.test4sandbox.db.dao.EmployeeDbService;
import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;
import com.itgnostic.test4sandbox.errors.RestApiErrors;
import com.itgnostic.test4sandbox.errors.ValueErrors;
import com.itgnostic.test4sandbox.utils.EmployeeUtils;
import com.itgnostic.test4sandbox.utils.TextUtils;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.itgnostic.test4sandbox.errors.DbErrors.*;

@Service
public class EmployeeService {
    private final EmployeeDbService employeeDbService;

    public EmployeeService(EmployeeDbService employeeDbService) {
        this.employeeDbService = employeeDbService;
    }

    public OperationResult add(String firstName, String lastName, String position, Long supervisor) {
        OperationResult out = prapareOperationResult(firstName, lastName, supervisor);

        if (out.hasErrors())
            return out;

        EmployeeEntity e = new EmployeeEntity();
        e.setFirstName(firstName.trim());
        e.setLastName(lastName.trim());
        e.setSupervisor(supervisor);
        e.setPosition(position);

        Long newId = employeeDbService.add(e);
        if (newId == null)
            out.addError(DB_SAVE_NEW_ERROR);
        else
            out.addResult(employeeDbService.get(newId), this);

        if (newId != null && supervisor != null)
            addOrRemoveSubForSupervisor(supervisor, newId, false);

        return out;
    }

    public OperationResult get(Long id) {
        OperationResult out = new OperationResult();
        if (id == null) {
            out.addError(ValueErrors.ID_IS_NULL.getErrorText());
            return out;
        }
        else if (id < 1) {
            out.addError(ValueErrors.ID_IS_ZERO_OR_MINUS.getErrorText());
            return out;
        }

        EmployeeEntity e = employeeDbService.get(id);
        if (e == null)
            out.addError(EMPLOYEE_NOT_FOUND.getErrorText().formatted(id));
        else
            out.addResult(e, this);

        return out;
    }

    public OperationResult get(long page, long lim) {
        OperationResult out = new OperationResult();

        if (page < 0)
            out.addError(RestApiErrors.BAD_PARAM.getErrorText().formatted("page", page));
        if (lim < 1)
            out.addError(RestApiErrors.BAD_PARAM.getErrorText().formatted("limit", lim));

        if (out.hasErrors())
            return out;

        List<EmployeeEntity> eList = employeeDbService.get(page, lim);
        if (eList == null)
            out.addError(DB_ERROR);
        else if (eList.isEmpty())
            out.addError(EMPLOYEE_GET_LIMITS.getErrorText().formatted(page, lim));
        else
            out.addResult(eList, this);

        return out;
    }

    public OperationResult del(long id) {
        OperationResult out = new OperationResult();
        EmployeeEntity deleteEntity = employeeDbService.get(id);

        if (deleteEntity == null)
            out.addError(EMPLOYEE_NOT_FOUND.getErrorText().formatted(id));

        return out.hasErrors()
                ? out
                : del(deleteEntity);
    }

    public OperationResult del(EmployeeEntity e) {
        OperationResult out = new OperationResult();
        if (e.getId() == null) {
            out.addError(ID_IS_NULL);
            return out;
        }

        if (e.getSupervisor() != null)
            addOrRemoveSubForSupervisor(e.getSupervisor(), e.getId(), true);

        if (!e.getSubordinates().isEmpty())
            addOrRemoveSupervisorFor(e.getId(), e.getSubordinates(), true);

        out.addResult(employeeDbService.del(e));
        return out;
    }

    /**
     * Updates an employee and keeps the supervisor / subordinate links of the other employees in sync.
     *
     * @param newSubordinates the new subordinate ids, or {@code null} to keep the current ones
     */
    public OperationResult modify(Long id, String newFirstName, String newLastName, String newPosition, Long newSupervisor, Set<Long> newSubordinates) {
        OperationResult out = prapareOperationResult(newFirstName, newLastName, newSupervisor);
        if (id == null) {
            out.addError(EMPLOYEES_ID_IS_NULL);
            return out;
        }

        EmployeeEntity editEntity = employeeDbService.get(id);

        if (editEntity == null)
            out.addError(EMPLOYEE_NOT_FOUND.getErrorText().formatted(id));

        if (out.hasErrors())
            return out;

        Set<Long> oldSubordinates = Set.copyOf(orEmpty(editEntity.getSubordinates()));
        Set<Long> subordinates = newSubordinates == null ? oldSubordinates : newSubordinates;

        if (subordinates.contains(id))
            out.addError(ValueErrors.EMPLOYEE_ID_IN_SUBS.getErrorText());
        if (newSupervisor != null && subordinates.contains(newSupervisor))
            out.addError(ValueErrors.SUPERVISOR_ID_IN_SUBS.getErrorText());

        if (out.hasErrors())
            return out;

        if (!EmployeeUtils.someChanges(editEntity, newFirstName, newLastName, newPosition, newSupervisor, subordinates)) {
            out.addError(NO_CHANGES);
            return out;
        }

        Long oldSupervisorId = editEntity.getSupervisor();

        EmployeeEntity resultEntity = employeeDbService.modify(
                EmployeeUtils.updateValues(
                        editEntity.clone(), newFirstName, newLastName, newPosition, newSupervisor, new HashSet<>(subordinates)));

        out.addResult(resultEntity, this); // null -> BAD_RESULT error

        if (resultEntity == null)
            return out;

        if (!Objects.equals(oldSupervisorId, newSupervisor)) {
            if (oldSupervisorId != null)
                addOrRemoveSubForSupervisor(oldSupervisorId, id, true);

            if (newSupervisor != null)
                addOrRemoveSubForSupervisor(newSupervisor, id, false);
        }

        addOrRemoveSupervisorFor(id, Sets.difference(oldSubordinates, subordinates), true);
        addOrRemoveSupervisorFor(id, Sets.difference(subordinates, oldSubordinates), false);

        return out;
    }

    public OperationResult getList(Collection<Long> ids) {
        OperationResult out = new OperationResult();

        if (ids == null) {
            out.addError(ValueErrors.ID_LIST_IS_NULL_OR_EMPTY.getErrorText());
            return out;
        }

        Set<Long> resultIds = ids.parallelStream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (resultIds.isEmpty()) {
            out.addError(ValueErrors.ID_LIST_IS_NULL_OR_EMPTY.getErrorText());
            return out;
        }

        List<EmployeeEntity> findEntities = employeeDbService.getList(resultIds);

        if (findEntities == null || findEntities.isEmpty()) {
            out.addError(
                    EMPLOYEE_NOT_FOUND_LIST.getErrorText().formatted(
                            ids.stream()
                                .filter(Objects::nonNull)
                                .map(String::valueOf)
                                .collect(Collectors.joining(","))));
        }
        else
            out.addResult(findEntities, this);


        if (findEntities != null) {
            resultIds.removeAll(findEntities.parallelStream().filter(Objects::nonNull).map(EmployeeEntity::getId).filter(Objects::nonNull).collect(Collectors.toSet()));

            if (!resultIds.isEmpty())
                out.addError(EMPLOYEE_NOT_FOUND_LIST.getErrorText().formatted(
                        resultIds.stream().map(String::valueOf).collect(Collectors.joining(","))));
        }

        return out;
    }

    public Long getTotal() {
        return employeeDbService.getTotal();
    }

    public OperationResult getPossibleSupervisors(Long subId) {
        List<EmployeeEntity> supervisors = employeeDbService.getPossibleSupervisors(subId)
                .stream()
                .filter(e -> !Objects.equals(e.getId(), subId))
                .filter(e -> e.getSupervisor() == null || !Objects.equals(e.getSupervisor(), subId))
                .filter(e -> !e.getSubordinates().contains(subId)).toList();

        OperationResult out = new OperationResult();
        out.addResult(supervisors, this);

        return out;
    }

    private OperationResult prapareOperationResult(String firstName, String lastName, Long supervisor) {
        OperationResult out = new OperationResult();

        if (TextUtils.isBlank(firstName))
            out.addError(EMPLOYEE_NOT_SET_FIRST_NAME);

        if (TextUtils.isBlank(lastName))
            out.addError(EMPLOYEE_NOT_SET_LAST_NAME);

        if (supervisor != null) {
            EmployeeEntity superVisorEntry = employeeDbService.get(supervisor.intValue());

            if (superVisorEntry == null)
                out.addError(SUPERVISOR_NOT_FOUND.getErrorText().formatted(supervisor));
        }

        return out;
    }

    // Entities returned by the DAO are managed by Hibernate: never change them in place,
    // always modify a copy, otherwise the DAO sees "no changes" and nothing is committed.

    private void addOrRemoveSubForSupervisor(long supervisorId, long subId, boolean remove) {
        EmployeeEntity superVisor = employeeDbService.get(supervisorId);
        if (superVisor == null)
            return;

        Set<Long> subs = new HashSet<>(orEmpty(superVisor.getSubordinates()));
        boolean changed = remove ? subs.remove(subId) : subs.add(subId);

        if (changed) {
            EmployeeEntity copy = superVisor.clone();
            copy.setSubordinates(subs);
            employeeDbService.modify(copy);
        }
    }

    private void addOrRemoveSupervisorFor(long supervisorId, Set<Long> subIds, boolean remove) {
        for (Long subId : subIds) {
            EmployeeEntity subE = employeeDbService.get(subId);
            if (subE == null)
                continue;

            Long currentSupervisor = subE.getSupervisor();
            if (remove) {
                if (Objects.equals(currentSupervisor, supervisorId))
                    setSupervisor(subE, null);
            }
            else if (!Objects.equals(currentSupervisor, supervisorId)) {
                // the employee leaves the team of the previous supervisor
                if (currentSupervisor != null)
                    addOrRemoveSubForSupervisor(currentSupervisor, subId, true);

                setSupervisor(subE, supervisorId);
            }
        }
    }

    private void setSupervisor(EmployeeEntity e, Long supervisorId) {
        EmployeeEntity copy = e.clone();
        copy.setSupervisor(supervisorId);
        employeeDbService.modify(copy);
    }

    private static Set<Long> orEmpty(Set<Long> set) {
        return set == null ? Set.of() : set;
    }

}
