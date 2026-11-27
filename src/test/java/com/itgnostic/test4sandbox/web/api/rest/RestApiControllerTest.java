package com.itgnostic.test4sandbox.web.api.rest;

import com.itgnostic.test4sandbox.db.dao.EmployeeDbService;
import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;
import com.itgnostic.test4sandbox.service.EmployeeService;
import com.itgnostic.test4sandbox.service.OperationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Set;

import static com.itgnostic.test4sandbox.TestEntities.employee;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Controller tests with a mocked {@link EmployeeService}; no Spring context or database involved. */
class RestApiControllerTest {
    private static final String URL = "/rest/api/employee";

    private EmployeeService service;
    private MockMvc mvc;

    /** Only used to turn entities into response models inside {@link OperationResult}. */
    private final EmployeeService modelMapper = new EmployeeService(mock(EmployeeDbService.class));

    @BeforeEach
    void setUp() {
        service = mock(EmployeeService.class);
        mvc = MockMvcBuilders.standaloneSetup(new RestApiController(service)).build();
    }

    private OperationResult resultOf(EmployeeEntity... employees) {
        OperationResult result = new OperationResult();
        for (EmployeeEntity e : employees)
            result.addResult(e, modelMapper);
        return result;
    }

    private OperationResult errorOf(String error) {
        OperationResult result = new OperationResult();
        result.addError(error);
        return result;
    }

    // ---------- GET /employee ----------

    @Test
    void getEmployee() throws Exception {
        when(service.get(1L)).thenReturn(resultOf(employee(1L, "John", "Doe")));

        mvc.perform(get(URL).param("id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].id").value("1"))
                .andExpect(jsonPath("$.result[0].fullName").value("John Doe (1)"));
    }

    @Test
    void getEmployeeValidatesId() throws Exception {
        mvc.perform(get(URL).param("id", "abc"))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.errors[0]").value("Param 'id' has bad value 'abc'"));
        mvc.perform(get(URL).param("id", " "))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.errors[0]").value("There is no value of param id"));
        mvc.perform(get(URL))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void getEmployeeNotFound() throws Exception {
        when(service.get(9L)).thenReturn(errorOf("Not found Employee by id '9'"));

        mvc.perform(get(URL).param("id", "9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0]").value(containsString("Not found Employee by id '9'")));
    }

    // ---------- PUT /employee ----------

    @Test
    void putEmployee() throws Exception {
        when(service.modify(anyLong(), any(), any(), any(), any(), any()))
                .thenReturn(resultOf(employee(1L, "John", "Doe")));

        mvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":"1","firstName":"John","lastName":"Doe","position":"Dev","supervisor":"2","subordinates":"3,4"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].id").value("1"));

        verify(service).modify(1L, "John", "Doe", "Dev", 2L, Set.of(3L, 4L));
    }

    @Test
    void putEmployeeWithoutSupervisorAndSubordinates() throws Exception {
        when(service.modify(anyLong(), any(), any(), any(), any(), any()))
                .thenReturn(resultOf(employee(1L, "John", "Doe")));

        mvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":"1","firstName":"John","lastName":"Doe","position":"Dev","supervisor":""}"""))
                .andExpect(status().isOk());

        // subordinates not sent -> null = keep the current ones
        verify(service).modify(1L, "John", "Doe", "Dev", null, null);
    }

    @Test
    void putEmployeeWithEmptySubordinatesClearsThem() throws Exception {
        when(service.modify(anyLong(), any(), any(), any(), any(), any()))
                .thenReturn(resultOf(employee(1L, "John", "Doe")));

        mvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":"1","firstName":"John","lastName":"Doe","subordinates":""}"""))
                .andExpect(status().isOk());

        verify(service).modify(1L, "John", "Doe", null, null, Set.of());
    }

    @Test
    void putEmployeeValidation() throws Exception {
        // employee can't supervise himself
        mvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":"1","firstName":"John","lastName":"Doe","supervisor":"1"}"""))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.errors[0]").value("Employee can't be a supervisor for yourself"));

        // own id / supervisor among subordinates, missing names
        mvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":"1","supervisor":"2","subordinates":"1,2"}"""))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.errors.length()").value(4));

        // bad id and supervisor
        mvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":"x","firstName":"John","lastName":"Doe","supervisor":"y"}"""))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.errors[0]").value("Param 'id' has bad value 'x'"))
                .andExpect(jsonPath("$.errors[1]").value("Param 'supervisor' has bad value 'y'"));

        verifyNoInteractions(service);
    }

    @Test
    void putEmployeeServiceError() throws Exception {
        when(service.modify(anyLong(), any(), any(), any(), any(), any())).thenReturn(errorOf("No changes"));

        mvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":"1","firstName":"John","lastName":"Doe"}"""))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0]").value(containsString("No changes")));
    }

    // ---------- POST /employee ----------

    @Test
    void postEmployee() throws Exception {
        when(service.add(any(), any(), any(), any())).thenReturn(resultOf(employee(7L, "John", "Doe")));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"John","lastName":"Doe","position":"Dev","supervisor":"2"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("7"));

        verify(service).add("John", "Doe", "Dev", 2L);
    }

    @Test
    void postEmployeeIgnoresNonNumericSupervisor() throws Exception {
        when(service.add(any(), any(), any(), any())).thenReturn(resultOf(employee(7L, "John", "Doe")));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"John","lastName":"Doe","supervisor":"boss"}"""))
                .andExpect(status().isOk());

        verify(service).add("John", "Doe", null, null);
    }

    @Test
    void postEmployeeValidation() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"lastName\":\" \"}"))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.errors[0]").value("There is no value of param firstName"))
                .andExpect(jsonPath("$.errors[1]").value("There is no value of param lastName"));

        verifyNoInteractions(service);
    }

    @Test
    void postEmployeeServiceError() throws Exception {
        when(service.add(any(), any(), any(), any())).thenReturn(errorOf("Not found Supervisor by id '2'"));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"John","lastName":"Doe","supervisor":"2"}"""))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0]").value(containsString("Not found Supervisor by id '2'")));
    }

    // ---------- DELETE /employee ----------

    @Test
    void deleteEmployee() throws Exception {
        when(service.del(5L)).thenReturn(new OperationResult());

        mvc.perform(delete(URL).param("id", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("User with id '5' was deleted"));
    }

    @Test
    void deleteEmployeeValidationAndNotFound() throws Exception {
        mvc.perform(delete(URL).param("id", "5x"))
                .andExpect(status().isPreconditionFailed());
        verifyNoInteractions(service);

        when(service.del(5L)).thenReturn(errorOf("Not found Employee by id '5'"));
        mvc.perform(delete(URL).param("id", "5"))
                .andExpect(status().isNotFound());
    }

    // ---------- GET /employee/list ----------

    @Test
    void getEmployeesList() throws Exception {
        when(service.getList(anyCollection()))
                .thenReturn(resultOf(employee(1L, "A", "A"), employee(2L, "B", "B")));

        mvc.perform(get(URL + "/list").param("ids", "1,2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.length()").value(2));

        verify(service).getList(Set.of(1L, 2L));
    }

    @Test
    void getEmployeesListValidation() throws Exception {
        mvc.perform(get(URL + "/list").param("ids", "1,a"))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.errors[0]").value("Param 'ids' has bad value '1,a'"));

        verifyNoInteractions(service);
    }

    // ---------- GET /employee/page ----------

    @Test
    void getEmployeesPage() throws Exception {
        when(service.get(0L, 5L)).thenReturn(resultOf(employee(1L, "A", "A")));

        mvc.perform(get(URL + "/page").param("p", "0").param("lim", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].id").value("1"));
    }

    @Test
    void getEmployeesPageValidation() throws Exception {
        mvc.perform(get(URL + "/page").param("p", "x").param("lim", "5"))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.errors[0]").value("Param 'p' has bad value 'x'"));
        mvc.perform(get(URL + "/page").param("p", "0").param("lim", "x"))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.errors[0]").value("Param 'lim' has bad value 'x'"));

        verifyNoInteractions(service);
    }

    @Test
    void getEmployeesPageNotFound() throws Exception {
        when(service.get(9L, 5L)).thenReturn(errorOf("Not found Employee by page '9' and limit '5'"));

        mvc.perform(get(URL + "/page").param("p", "9").param("lim", "5"))
                .andExpect(status().isNotFound());
    }

    // ---------- GET /employee/total ----------

    @Test
    void getTotal() throws Exception {
        when(service.getTotal()).thenReturn(3L);

        mvc.perform(get(URL + "/total"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3));
    }

    @Test
    void getTotalDbError() throws Exception {
        when(service.getTotal()).thenReturn(null);

        mvc.perform(get(URL + "/total"))
                .andExpect(status().isNotFound());
    }

    // ---------- GET /employee/supervisors ----------

    @Test
    void getPossibleSupervisors() throws Exception {
        when(service.getPossibleSupervisors(1L)).thenReturn(resultOf(employee(2L, "Big", "Boss")));

        mvc.perform(get(URL + "/supervisors").param("id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].fullName").value("Big Boss (2)"));
    }

    @Test
    void getPossibleSupervisorsForNewEmployeeAndNoCandidates() throws Exception {
        when(service.getPossibleSupervisors(null)).thenReturn(new OperationResult());

        mvc.perform(get(URL + "/supervisors").param("id", ""))
                .andExpect(status().isNotFound());

        verify(service).getPossibleSupervisors(null);
    }
}
