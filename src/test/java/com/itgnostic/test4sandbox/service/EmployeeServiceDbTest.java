package com.itgnostic.test4sandbox.service;

import com.itgnostic.test4sandbox.TestDatabase;
import com.itgnostic.test4sandbox.db.dao.impl.EmployeeDbServiceImpl;
import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link EmployeeService} on top of the real DAO and an in-memory database.
 * Every check reads the rows back through a separate, fresh session, so it only passes
 * when the supervisor / subordinate links were really committed.
 */
class EmployeeServiceDbTest {
    private static SessionFactory sessionFactory;

    private EmployeeService service;

    @BeforeAll
    static void createSessionFactory() {
        sessionFactory = TestDatabase.createSessionFactory();
    }

    @AfterAll
    static void closeSessionFactory() {
        sessionFactory.close();
    }

    @BeforeEach
    void setUp() {
        sessionFactory.getSchemaManager().truncateMappedObjects();
        service = new EmployeeService(new EmployeeDbServiceImpl(sessionFactory));
    }

    private long add(String name, Long supervisor) {
        OperationResult result = service.add(name, "Test", null, supervisor);
        assertThat(result.hasErrors()).as(result.getErrorDetails()).isFalse();
        return Long.parseLong(result.getResultList().getFirst().id());
    }

    /** Reads the committed state of an employee. */
    private EmployeeEntity stored(long id) {
        try (Session s = sessionFactory.openSession()) {
            return s.find(EmployeeEntity.class, id);
        }
    }

    @Test
    void addLinksNewEmployeeToSupervisor() {
        long boss = add("Boss", null);
        long john = add("John", boss);

        assertThat(stored(john).getSupervisor()).isEqualTo(boss);
        assertThat(stored(boss).getSubordinates()).containsExactly(john);
    }

    @Test
    void changingSupervisorMovesEmployeeBetweenTeams() {
        long oldBoss = add("OldBoss", null);
        long newBoss = add("NewBoss", null);
        long john = add("John", oldBoss);

        OperationResult result = service.modify(john, "John", "Test", null, newBoss, null);

        assertThat(result.hasErrors()).as(result.getErrorDetails()).isFalse();
        assertThat(stored(john).getSupervisor()).isEqualTo(newBoss);
        assertThat(stored(oldBoss).getSubordinates()).isEmpty();
        assertThat(stored(newBoss).getSubordinates()).containsExactly(john);
    }

    @Test
    void addingSubordinateSetsItsSupervisorAndRemovesItFromPreviousTeam() {
        long otherBoss = add("OtherBoss", null);
        long sub = add("Sub", otherBoss);
        long john = add("John", null);

        OperationResult result = service.modify(john, "John", "Test", null, null, Set.of(sub));

        assertThat(result.hasErrors()).as(result.getErrorDetails()).isFalse();
        assertThat(stored(john).getSubordinates()).containsExactly(sub);
        assertThat(stored(sub).getSupervisor()).isEqualTo(john);
        assertThat(stored(otherBoss).getSubordinates()).isEmpty();
    }

    @Test
    void removingSubordinateClearsItsSupervisor() {
        long john = add("John", null);
        long sub = add("Sub", john);

        OperationResult result = service.modify(john, "John", "Test", null, null, Set.of());

        assertThat(result.hasErrors()).as(result.getErrorDetails()).isFalse();
        assertThat(stored(john).getSubordinates()).isEmpty();
        assertThat(stored(sub).getSupervisor()).isNull();
    }

    @Test
    void editWithoutSubordinatesKeepsThem() {
        long john = add("John", null);
        long sub = add("Sub", john);

        // what the UI sends: no subordinates at all
        OperationResult result = service.modify(john, "Johnny", "Test", "Lead", null, null);

        assertThat(result.hasErrors()).as(result.getErrorDetails()).isFalse();
        assertThat(stored(john).getFirstName()).isEqualTo("Johnny");
        assertThat(stored(john).getSubordinates()).containsExactly(sub);
        assertThat(stored(sub).getSupervisor()).isEqualTo(john);
    }

    @Test
    void deleteUnlinksSupervisorAndSubordinates() {
        long boss = add("Boss", null);
        long john = add("John", boss);
        long sub = add("Sub", john);

        OperationResult result = service.del(john);

        assertThat(result.hasErrors()).as(result.getErrorDetails()).isFalse();
        assertThat(stored(john)).isNull();
        assertThat(stored(boss).getSubordinates()).isEmpty();
        assertThat(stored(sub).getSupervisor()).isNull();
    }
}
