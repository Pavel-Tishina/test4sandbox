package com.itgnostic.test4sandbox;

import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashSet;
import java.util.Set;

/** Builds {@link EmployeeEntity} instances for tests (the id has no public setter). */
public final class TestEntities {
    private TestEntities() {}

    public static EmployeeEntity employee(Long id, String firstName, String lastName) {
        return employee(id, firstName, lastName, null, null, Set.of());
    }

    public static EmployeeEntity employee(Long id, String firstName, String lastName, String position,
                                          Long supervisor, Set<Long> subordinates) {
        EmployeeEntity e = new EmployeeEntity();
        ReflectionTestUtils.setField(e, "id", id);
        e.setFirstName(firstName);
        e.setLastName(lastName);
        e.setPosition(position);
        e.setSupervisor(supervisor);
        e.setSubordinates(new HashSet<>(subordinates));
        return e;
    }
}
