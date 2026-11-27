package com.itgnostic.test4sandbox.service;

import com.itgnostic.test4sandbox.db.dao.EmployeeDbService;
import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;
import com.itgnostic.test4sandbox.web.api.rest.model.RespEmployeeModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.itgnostic.test4sandbox.TestEntities.employee;
import static com.itgnostic.test4sandbox.common.Const.DT;
import static com.itgnostic.test4sandbox.errors.DbErrors.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OperationResultTest {
    private EmployeeDbService db;
    private EmployeeService service;

    @BeforeEach
    void setUp() {
        db = mock(EmployeeDbService.class);
        service = new EmployeeService(db); // used to resolve supervisor names
    }

    @Test
    void newResultIsEmptySuccess() {
        OperationResult result = new OperationResult();

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.hasErrors()).isFalse();
        assertThat(result.getResultList()).isEmpty();
        assertThat(result.getErrorDetails()).isEqualTo("No errors");
        assertThat(result.getResultsAsList()).isEmpty();
    }

    @Test
    void addEntityResultMapsAllFields() {
        when(db.get(2L)).thenReturn(employee(2L, "Big", "Boss"));
        EmployeeEntity e = employee(1L, "John", "Doe", "Dev", 2L, Set.of());

        OperationResult result = new OperationResult();
        result.addResult(e, service);

        assertThat(result.getResultList()).containsExactly(new RespEmployeeModel(
                "1", "John", "Doe", "John Doe (1)", "Dev", "Big Boss (2)", "2", DT.format(e.getCreated())));
        assertThat(result.isSuccess()).isTrue();
    }

    @Test
    void addNullEntityIsBadResult() {
        OperationResult result = new OperationResult();
        result.addResult((EmployeeEntity) null, service);

        assertThat(result.getErrorList()).containsExactly(BAD_RESULT.getErrorText());
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void addCollection() {
        OperationResult result = new OperationResult();
        result.addResult(List.of(employee(1L, "A", "A"), employee(2L, "B", "B")), service);

        assertThat(result.getResultList()).extracting(RespEmployeeModel::id).containsExactly("1", "2");
    }

    @Test
    void addNullCollectionIsDbError() {
        OperationResult result = new OperationResult();
        result.addResult((Collection<EmployeeEntity>) null, service);

        assertThat(result.getErrorList()).containsExactly(DB_ERROR.getErrorText());
    }

    @Test
    void addBooleanResult() {
        OperationResult ok = new OperationResult();
        ok.addResult(true);
        assertThat(ok.hasErrors()).isFalse();

        OperationResult failed = new OperationResult();
        failed.addResult(false);
        failed.addResult(null);
        assertThat(failed.getErrorList()).containsExactly(DB_ERROR.getErrorText(), DB_ERROR.getErrorText());
    }

    @Test
    void constructorDispatchesOnResultType() {
        assertThat(new OperationResult(employee(1L, "A", "A"), service).getResultList()).hasSize(1);
        assertThat(new OperationResult(List.of(employee(1L, "A", "A"), employee(2L, "B", "B")), service)
                .getResultList()).hasSize(2);
        assertThat(new OperationResult(null, service).getErrorList()).containsExactly(BAD_RESULT.getErrorText());
        assertThat(new OperationResult("something else", service).isSuccess()).isTrue();
    }

    @Test
    void isSuccessWhenThereAreResultsDespiteErrors() {
        OperationResult result = new OperationResult();
        result.addResult(employee(1L, "A", "A"), service);
        result.addError("partial failure");

        assertThat(result.hasErrors()).isTrue();
        assertThat(result.isSuccess()).isTrue();
    }

    @Test
    void errorDetailsListsAllErrors() {
        OperationResult result = new OperationResult();
        result.addError("first");
        result.addError(NO_CHANGES);
        result.addError();

        assertThat(result.getErrorDetails())
                .isEqualTo("Result has 3 errors: first\n\t" + NO_CHANGES.getErrorText() + "\n\t" + DB_ERROR.getErrorText());
    }

    @Test
    void resultsAsListContainsMapsAndSkipsIncompleteEmployees() {
        EmployeeEntity complete = employee(1L, "John", "Doe");
        EmployeeEntity withoutId = employee(null, "No", "Id");

        OperationResult result = new OperationResult();
        result.addResult(complete, service);
        result.addResult(withoutId, service);

        assertThat(result.getResultList()).hasSize(2); // incomplete one is stored as an empty model...
        List<Map<String, Object>> maps = result.getResultsAsList();
        assertThat(maps).hasSize(1);                   // ...but not exported
        assertThat(maps.getFirst()).containsEntry("id", "1")
                .containsEntry("firstName", "John")
                .containsEntry("lastName", "Doe")
                .containsEntry("fullName", "John Doe (1)")
                .containsEntry("position", "")
                .containsEntry("supervisor", "")
                .containsEntry("supervisorFullName", "")
                .containsEntry("created", DT.format(complete.getCreated()));
    }
}
