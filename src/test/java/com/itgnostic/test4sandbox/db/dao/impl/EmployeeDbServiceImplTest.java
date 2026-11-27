package com.itgnostic.test4sandbox.db.dao.impl;

import com.itgnostic.test4sandbox.TestDatabase;
import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static com.itgnostic.test4sandbox.TestEntities.employee;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the DAO against a real, throw-away in-memory H2 database,
 * so the HQL queries and the entity mapping are exercised too.
 */
class EmployeeDbServiceImplTest {
    private static SessionFactory sessionFactory;

    private EmployeeDbServiceImpl dao;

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
        dao = new EmployeeDbServiceImpl(sessionFactory);
    }

    private Long addNew(String firstName, String lastName) {
        return dao.add(employee(null, firstName, lastName));
    }

    @Test
    void addAssignsIdAndPersists() {
        Long id = addNew("John", "Doe");

        assertThat(id).isNotNull().isPositive();
        EmployeeEntity loaded = dao.get(id);
        assertThat(loaded.getFirstName()).isEqualTo("John");
        assertThat(loaded.getLastName()).isEqualTo("Doe");
        assertThat(loaded.getCreated()).isNotNull();
    }

    @Test
    void addRejectsEntityThatAlreadyHasId() {
        assertThat(dao.add(employee(42L, "John", "Doe"))).isNull();
        assertThat(dao.getTotal()).isZero();
    }

    @Test
    void getReturnsNullForUnknownId() {
        assertThat(dao.get(999)).isNull();
    }

    @Test
    void getPageReturnsRequestedSlice() {
        for (int i = 0; i < 7; i++)
            addNew("First" + i, "Last" + i);

        assertThat(dao.get(0, 5)).hasSize(5);
        assertThat(dao.get(1, 5)).extracting(EmployeeEntity::getFirstName).containsExactly("First5", "First6");
        assertThat(dao.get(2, 5)).isEmpty();
    }

    @Test
    void getListReturnsOnlyExistingIds() {
        Long a = addNew("A", "A");
        Long b = addNew("B", "B");
        addNew("C", "C");

        assertThat(dao.getList(List.of(a, b, 999L))).extracting(EmployeeEntity::getId).containsExactlyInAnyOrder(a, b);
        assertThat(dao.getList(List.of(999L))).isEmpty();
    }

    @Test
    void getPossibleSupervisorsReturnsAllEmployees() {
        addNew("A", "A");
        addNew("B", "B");

        assertThat(dao.getPossibleSupervisors(null)).hasSize(2);
    }

    @Test
    void modifyUpdatesChangedFields() {
        Long supervisorId = addNew("Boss", "Big");
        Long id = addNew("John", "Doe");

        EmployeeEntity changed = dao.get(id).clone();
        changed.setFirstName("Johnny");
        changed.setPosition("Developer");
        changed.setSupervisor(supervisorId);
        changed.setSubordinates(Set.of(5L, 6L));

        EmployeeEntity result = dao.modify(changed);

        assertThat(result).isNotNull();
        EmployeeEntity loaded = dao.get(id);
        assertThat(loaded.getFirstName()).isEqualTo("Johnny");
        assertThat(loaded.getLastName()).isEqualTo("Doe");
        assertThat(loaded.getPosition()).isEqualTo("Developer");
        assertThat(loaded.getSupervisor()).isEqualTo(supervisorId);
        assertThat(loaded.getSubordinates()).containsExactlyInAnyOrder(5L, 6L);
    }

    @Test
    void modifyReturnsNullWhenNothingChanged() {
        Long id = addNew("John", "Doe");

        assertThat(dao.modify(dao.get(id).clone())).isNull();
    }

    @Test
    void modifyReturnsNullForUnknownOrInvalidEntity() {
        assertThat(dao.modify(null)).isNull();
        assertThat(dao.modify(employee(null, "John", "Doe"))).isNull();
        assertThat(dao.modify(employee(999L, "John", "Doe"))).isNull();
    }

    @Test
    void modifyRejectsDifferentCreationDate() {
        Long id = addNew("John", "Doe");
        // a fresh entity with the same id has a different 'created' timestamp
        EmployeeEntity other = employee(id, "Changed", "Doe");
        other.getCreated().setTime(0);

        assertThat(dao.modify(other)).isNull();
    }

    @Test
    void delRemovesEmployee() {
        Long id = addNew("John", "Doe");

        assertThat(dao.del(dao.get(id))).isTrue();
        assertThat(dao.get(id)).isNull();
        assertThat(dao.getTotal()).isZero();
    }

    @Test
    void delWithoutIdReturnsNull() {
        assertThat(dao.del(employee(null, "John", "Doe"))).isNull();
    }

    @Test
    void getTotalCountsEmployees() {
        assertThat(dao.getTotal()).isZero();

        addNew("A", "A");
        addNew("B", "B");

        assertThat(dao.getTotal()).isEqualTo(2);
    }

    @Test
    void delUnknownEmployeeReturnsFalse() {
        assertThat(dao.del(employee(999L, "John", "Doe"))).isFalse();
    }

    /** Regression: one shared Session used by parallel requests made some of them fail with HTTP 500. */
    @Test
    void parallelRequestsDoNotInterfere() throws Exception {
        for (int i = 0; i < 12; i++)
            addNew("First" + i, "Last" + i);

        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                int n = i;
                futures.add(pool.submit(() -> {
                    switch (n % 3) {
                        case 0 -> assertThat(dao.get(0, 5)).hasSize(5);
                        case 1 -> assertThat(dao.getTotal()).isEqualTo(12);
                        default -> assertThat(dao.getPossibleSupervisors(null)).hasSize(12);
                    }
                    return null;
                }));
            }
            for (Future<?> f : futures)
                f.get(); // rethrows any failure
        }
    }
}
