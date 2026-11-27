package com.itgnostic.test4sandbox.service;

import com.itgnostic.test4sandbox.db.dao.EmployeeDbService;
import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;
import com.itgnostic.test4sandbox.web.api.rest.model.RespEmployeeModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static com.itgnostic.test4sandbox.TestEntities.employee;
import static com.itgnostic.test4sandbox.errors.DbErrors.*;
import static com.itgnostic.test4sandbox.errors.ValueErrors.EMPLOYEE_ID_IN_SUBS;
import static com.itgnostic.test4sandbox.errors.ValueErrors.ID_IS_ZERO_OR_MINUS;
import static com.itgnostic.test4sandbox.errors.ValueErrors.SUPERVISOR_ID_IN_SUBS;
import static com.itgnostic.test4sandbox.errors.ValueErrors.ID_LIST_IS_NULL_OR_EMPTY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmployeeServiceTest {
    private EmployeeDbService db;
    private EmployeeService service;

    @BeforeEach
    void setUp() {
        db = mock(EmployeeDbService.class);
        service = new EmployeeService(db);
    }

    // ---------- add ----------

    @Test
    void addValidatesNames() {
        OperationResult result = service.add(" ", null, "Dev", null);

        assertThat(result.getErrorList()).containsExactly(
                EMPLOYEE_NOT_SET_FIRST_NAME.getErrorText(), EMPLOYEE_NOT_SET_LAST_NAME.getErrorText());
        verify(db, never()).add(any());
    }

    @Test
    void addFailsForUnknownSupervisor() {
        OperationResult result = service.add("John", "Doe", "Dev", 7L);

        assertThat(result.getErrorList()).containsExactly(SUPERVISOR_NOT_FOUND.getErrorText().formatted(7L));
        verify(db, never()).add(any());
    }

    @Test
    void addTrimsNamesAndReturnsNewEmployee() {
        when(db.add(any())).thenReturn(1L);
        when(db.get(1L)).thenReturn(employee(1L, "John", "Doe"));

        OperationResult result = service.add("  John ", " Doe ", "Dev", null);

        ArgumentCaptor<EmployeeEntity> saved = ArgumentCaptor.forClass(EmployeeEntity.class);
        verify(db).add(saved.capture());
        assertThat(saved.getValue().getFirstName()).isEqualTo("John");
        assertThat(saved.getValue().getLastName()).isEqualTo("Doe");
        assertThat(saved.getValue().getPosition()).isEqualTo("Dev");

        assertThat(result.hasErrors()).isFalse();
        assertThat(result.getResultList()).extracting(RespEmployeeModel::id).containsExactly("1");
    }

    @Test
    void addRegistersNewEmployeeAsSubordinateOfSupervisor() {
        EmployeeEntity boss = employee(2L, "Big", "Boss");
        when(db.get(2L)).thenReturn(boss);
        when(db.add(any())).thenReturn(1L);
        when(db.get(1L)).thenReturn(employee(1L, "John", "Doe", null, 2L, Set.of()));

        OperationResult result = service.add("John", "Doe", null, 2L);

        assertThat(result.hasErrors()).isFalse();
        assertThat(result.getResultList().getFirst().supervisorFullName()).isEqualTo("Big Boss (2)");

        ArgumentCaptor<EmployeeEntity> modified = ArgumentCaptor.forClass(EmployeeEntity.class);
        verify(db).modify(modified.capture());
        assertThat(modified.getValue().getId()).isEqualTo(2L);
        assertThat(modified.getValue().getSubordinates()).containsExactly(1L);
    }

    @Test
    void addReportsDbSaveError() {
        when(db.add(any())).thenReturn(null);

        OperationResult result = service.add("John", "Doe", null, null);

        assertThat(result.getErrorList()).containsExactly(DB_SAVE_NEW_ERROR.getErrorText());
        assertThat(result.isSuccess()).isFalse();
    }

    // ---------- get(id) ----------

    @Test
    void getByIdValidatesId() {
        assertThat(service.get(null).isSuccess()).isFalse();
        assertThat(service.get(0L).getErrorList()).containsExactly(ID_IS_ZERO_OR_MINUS.getErrorText());
        verifyNoInteractions(db);
    }

    @Test
    void getByIdNotFound() {
        assertThat(service.get(5L).getErrorList()).containsExactly(EMPLOYEE_NOT_FOUND.getErrorText().formatted(5L));
    }

    @Test
    void getByIdFound() {
        when(db.get(5L)).thenReturn(employee(5L, "John", "Doe"));

        OperationResult result = service.get(5L);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getResultList()).extracting(RespEmployeeModel::fullName).containsExactly("John Doe (5)");
    }

    // ---------- get(page, limit) ----------

    @Test
    void getPageValidatesParams() {
        OperationResult result = service.get(-1, 0);

        assertThat(result.getErrorList()).hasSize(2);
        verifyNoInteractions(db);
    }

    @Test
    void getPageHandlesDbErrorAndEmptyPage() {
        when(db.get(0L, 5L)).thenReturn(null);
        when(db.get(3L, 5L)).thenReturn(List.of());

        assertThat(service.get(0, 5).getErrorList()).containsExactly(DB_ERROR.getErrorText());
        assertThat(service.get(3, 5).getErrorList()).containsExactly(EMPLOYEE_GET_LIMITS.getErrorText().formatted(3L, 5L));
    }

    @Test
    void getPageReturnsEmployees() {
        when(db.get(0L, 5L)).thenReturn(List.of(employee(1L, "A", "A"), employee(2L, "B", "B")));

        assertThat(service.get(0, 5).getResultList()).extracting(RespEmployeeModel::id).containsExactly("1", "2");
    }

    // ---------- del ----------

    @Test
    void delUnknownEmployee() {
        OperationResult result = service.del(9L);

        assertThat(result.getErrorList()).containsExactly(EMPLOYEE_NOT_FOUND.getErrorText().formatted(9L));
        verify(db, never()).del(any());
    }

    @Test
    void delUnlinksSupervisorAndSubordinates() {
        EmployeeEntity boss = employee(2L, "Big", "Boss", null, null, Set.of(1L));
        EmployeeEntity sub = employee(3L, "Small", "Sub", null, 1L, Set.of());
        EmployeeEntity target = employee(1L, "John", "Doe", null, 2L, Set.of(3L));
        when(db.get(1L)).thenReturn(target);
        when(db.get(2L)).thenReturn(boss);
        when(db.get(3L)).thenReturn(sub);
        when(db.del(target)).thenReturn(true);

        OperationResult result = service.del(1L);

        assertThat(result.hasErrors()).isFalse();
        ArgumentCaptor<EmployeeEntity> modified = ArgumentCaptor.forClass(EmployeeEntity.class);
        verify(db, times(2)).modify(modified.capture());
        assertThat(modified.getAllValues()).anySatisfy(e -> {
            assertThat(e.getId()).isEqualTo(2L);
            assertThat(e.getSubordinates()).isEmpty();
        });
        assertThat(modified.getAllValues()).anySatisfy(e -> {
            assertThat(e.getId()).isEqualTo(3L);
            assertThat(e.getSupervisor()).isNull();
        });
        verify(db).del(target);
    }

    @Test
    void delReportsDbFailure() {
        EmployeeEntity target = employee(1L, "John", "Doe");
        when(db.get(1L)).thenReturn(target);
        when(db.del(target)).thenReturn(false);

        assertThat(service.del(1L).getErrorList()).containsExactly(DB_ERROR.getErrorText());
    }

    // ---------- modify ----------

    @Test
    void modifyRejectsMissingIdAndUnknownEmployee() {
        assertThat(service.modify(null, "John", "Doe", null, null, Set.of()).getErrorList())
                .contains(EMPLOYEES_ID_IS_NULL.getErrorText());
        assertThat(service.modify(4L, "John", "Doe", null, null, Set.of()).getErrorList())
                .containsExactly(EMPLOYEE_NOT_FOUND.getErrorText().formatted(4L));
        verify(db, never()).modify(any());
    }

    @Test
    void modifyWithoutChanges() {
        when(db.get(1L)).thenReturn(employee(1L, "John", "Doe", "Dev", null, Set.of()));

        OperationResult result = service.modify(1L, "John", "Doe", "Dev", null, Set.of());

        assertThat(result.getErrorList()).containsExactly(NO_CHANGES.getErrorText());
        verify(db, never()).modify(any());
    }

    @Test
    void modifySavesChangesOnce() {
        when(db.get(1L)).thenReturn(employee(1L, "John", "Doe", "Dev", null, Set.of()));
        when(db.modify(any())).then(returnsFirstArg());

        OperationResult result = service.modify(1L, "John", "Doe", "Lead", null, Set.of());

        assertThat(result.hasErrors()).isFalse();
        assertThat(result.getResultList()).singleElement()
                .satisfies(e -> assertThat(e.position()).isEqualTo("Lead"));
        verify(db, times(1)).modify(any());
    }

    @Test
    void modifyKeepsSubordinatesWhenNotGiven() {
        when(db.get(1L)).thenReturn(employee(1L, "John", "Doe", "Dev", null, Set.of(3L)));
        when(db.modify(any())).then(returnsFirstArg());

        OperationResult result = service.modify(1L, "John", "Doe", "Lead", null, null);

        assertThat(result.hasErrors()).isFalse();
        ArgumentCaptor<EmployeeEntity> modified = ArgumentCaptor.forClass(EmployeeEntity.class);
        verify(db, times(1)).modify(modified.capture());
        assertThat(modified.getValue().getSubordinates()).containsExactly(3L);
        verify(db, never()).get(3L);
    }

    @Test
    void modifyAddsSubordinateAndTakesItFromPreviousSupervisor() {
        EmployeeEntity otherBoss = employee(5L, "Other", "Boss", null, null, Set.of(3L));
        EmployeeEntity sub = employee(3L, "Small", "Sub", null, 5L, Set.of());
        when(db.get(1L)).thenReturn(employee(1L, "John", "Doe"));
        when(db.get(3L)).thenReturn(sub);
        when(db.get(5L)).thenReturn(otherBoss);
        when(db.modify(any())).then(returnsFirstArg());

        OperationResult result = service.modify(1L, "John", "Doe", null, null, Set.of(3L));

        assertThat(result.hasErrors()).isFalse();
        ArgumentCaptor<EmployeeEntity> modified = ArgumentCaptor.forClass(EmployeeEntity.class);
        verify(db, times(3)).modify(modified.capture());
        assertThat(modified.getAllValues()).anySatisfy(e -> {
            assertThat(e.getId()).isEqualTo(1L);
            assertThat(e.getSubordinates()).containsExactly(3L);
        });
        assertThat(modified.getAllValues()).anySatisfy(e -> {
            assertThat(e.getId()).isEqualTo(5L);
            assertThat(e.getSubordinates()).isEmpty();
        });
        assertThat(modified.getAllValues()).anySatisfy(e -> {
            assertThat(e.getId()).isEqualTo(3L);
            assertThat(e.getSupervisor()).isEqualTo(1L);
        });
        // managed entities must not be changed in place (the DAO would see no changes)
        assertThat(sub.getSupervisor()).isEqualTo(5L);
        assertThat(otherBoss.getSubordinates()).containsExactly(3L);
    }

    @Test
    void modifyRemovesSubordinate() {
        EmployeeEntity sub = employee(3L, "Small", "Sub", null, 1L, Set.of());
        when(db.get(1L)).thenReturn(employee(1L, "John", "Doe", null, null, Set.of(3L)));
        when(db.get(3L)).thenReturn(sub);
        when(db.modify(any())).then(returnsFirstArg());

        OperationResult result = service.modify(1L, "John", "Doe", null, null, Set.of());

        assertThat(result.hasErrors()).isFalse();
        ArgumentCaptor<EmployeeEntity> modified = ArgumentCaptor.forClass(EmployeeEntity.class);
        verify(db, times(2)).modify(modified.capture());
        assertThat(modified.getAllValues()).anySatisfy(e -> {
            assertThat(e.getId()).isEqualTo(3L);
            assertThat(e.getSupervisor()).isNull();
        });
    }

    @Test
    void modifyDoesNotTouchSubordinateThatHasAnotherSupervisorWhenRemoved() {
        when(db.get(1L)).thenReturn(employee(1L, "John", "Doe", null, null, Set.of(3L)));
        when(db.get(3L)).thenReturn(employee(3L, "Small", "Sub", null, 9L, Set.of()));
        when(db.modify(any())).then(returnsFirstArg());

        service.modify(1L, "John", "Doe", null, null, Set.of());

        verify(db, times(1)).modify(any()); // only the employee itself
    }

    @Test
    void modifyRejectsSupervisorOrSelfAmongSubordinates() {
        when(db.get(1L)).thenReturn(employee(1L, "John", "Doe", null, null, Set.of(3L)));
        when(db.get(3L)).thenReturn(employee(3L, "Small", "Sub", null, 1L, Set.of()));

        // current subordinate 3 (kept because subordinates == null) can't become the supervisor
        assertThat(service.modify(1L, "John", "Doe", null, 3L, null).getErrorList())
                .containsExactly(SUPERVISOR_ID_IN_SUBS.getErrorText());
        assertThat(service.modify(1L, "John", "Doe", null, null, Set.of(1L)).getErrorList())
                .containsExactly(EMPLOYEE_ID_IN_SUBS.getErrorText());
        verify(db, never()).modify(any());
    }

    @Test
    void modifyMovesEmployeeToNewSupervisor() {
        EmployeeEntity oldBoss = employee(2L, "Old", "Boss", null, null, Set.of(1L));
        EmployeeEntity newBoss = employee(3L, "New", "Boss", null, null, Set.of());
        when(db.get(1L)).thenReturn(employee(1L, "John", "Doe", null, 2L, Set.of()));
        when(db.get(2L)).thenReturn(oldBoss);
        when(db.get(3L)).thenReturn(newBoss);
        when(db.modify(any())).then(returnsFirstArg());

        OperationResult result = service.modify(1L, "John", "Doe", null, 3L, Set.of());

        assertThat(result.hasErrors()).isFalse();
        ArgumentCaptor<EmployeeEntity> modified = ArgumentCaptor.forClass(EmployeeEntity.class);
        verify(db, times(3)).modify(modified.capture());
        assertThat(modified.getAllValues()).anySatisfy(e -> {
            assertThat(e.getId()).isEqualTo(2L);
            assertThat(e.getSubordinates()).isEmpty();
        });
        assertThat(modified.getAllValues()).anySatisfy(e -> {
            assertThat(e.getId()).isEqualTo(3L);
            assertThat(e.getSubordinates()).containsExactly(1L);
        });
    }

    @Test
    void modifyReportsDbFailure() {
        when(db.get(1L)).thenReturn(employee(1L, "John", "Doe"));
        when(db.modify(any())).thenReturn(null);

        OperationResult result = service.modify(1L, "Johnny", "Doe", null, null, Set.of());

        assertThat(result.getErrorList()).containsExactly(BAD_RESULT.getErrorText());
        assertThat(result.isSuccess()).isFalse();
    }

    // ---------- getList ----------

    @Test
    void getListValidatesIds() {
        assertThat(service.getList(null).getErrorList()).containsExactly(ID_LIST_IS_NULL_OR_EMPTY.getErrorText());
        assertThat(service.getList(Arrays.asList(null, null)).getErrorList())
                .containsExactly(ID_LIST_IS_NULL_OR_EMPTY.getErrorText());
        verifyNoInteractions(db);
    }

    @Test
    void getListReportsMissingIds() {
        when(db.getList(any())).thenReturn(List.of(employee(1L, "A", "A")));

        OperationResult result = service.getList(List.of(1L, 2L));

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getResultList()).extracting(RespEmployeeModel::id).containsExactly("1");
        assertThat(result.getErrorList()).containsExactly(EMPLOYEE_NOT_FOUND_LIST.getErrorText().formatted("2"));
    }

    @Test
    void getListNothingFound() {
        when(db.getList(any())).thenReturn(List.of());

        OperationResult result = service.getList(List.of(1L));

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorList()).first().isEqualTo(EMPLOYEE_NOT_FOUND_LIST.getErrorText().formatted("1"));
    }

    // ---------- other ----------

    @Test
    void getTotalDelegatesToDb() {
        when(db.getTotal()).thenReturn(42L);

        assertThat(service.getTotal()).isEqualTo(42L);
    }

    @Test
    void getPossibleSupervisorsExcludesSelfSubordinatesAndCurrentSupervisor() {
        when(db.getPossibleSupervisors(1L)).thenReturn(List.of(
                employee(1L, "Self", "Self"),
                employee(2L, "Sub", "Direct", null, 1L, Set.of()),
                employee(3L, "Has", "Self", null, null, Set.of(1L)),
                employee(4L, "Free", "Boss")));

        OperationResult result = service.getPossibleSupervisors(1L);

        assertThat(result.getResultList()).extracting(RespEmployeeModel::id).containsExactly("4");
    }
}
