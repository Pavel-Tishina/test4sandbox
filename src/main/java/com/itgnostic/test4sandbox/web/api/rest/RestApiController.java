package com.itgnostic.test4sandbox.web.api.rest;

import com.itgnostic.test4sandbox.errors.RestApiErrors;
import com.itgnostic.test4sandbox.errors.ValueErrors;
import com.itgnostic.test4sandbox.web.api.rest.model.ReqEmployeeModel;
import com.itgnostic.test4sandbox.service.EmployeeService;
import com.itgnostic.test4sandbox.service.OperationResult;
import com.itgnostic.test4sandbox.utils.JsonUtils;
import com.itgnostic.test4sandbox.utils.RestApiUtils;
import com.itgnostic.test4sandbox.utils.TextUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.itgnostic.test4sandbox.errors.RestApiErrors.*;

@CrossOrigin(origins = "https://localhost:3000", maxAge = 3600)
@RestController
@RequestMapping(value = "/rest/api")
public class RestApiController {
    private List<String> errors = new ArrayList<>();

    private final EmployeeService employeeService;

    public RestApiController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @CrossOrigin(origins = "https://localhost:3000", maxAge = 3600)
    @RequestMapping(value = "/employee", method = RequestMethod.GET)
    public ResponseEntity<String> getEmployee(@RequestParam(value = "id") String id) {
        Long _id = null;
        errors = new ArrayList<>();

        if (TextUtils.isBlank(id))
            errors.add(NO_PARAM_VALUE.getErrorText().formatted("id"));
        else if (!id.matches("\\d+"))
            errors.add(BAD_PARAM.getErrorText().formatted("id", id));
        else
            _id = RestApiUtils.parseLong(id);

        if (!errors.isEmpty())
            return badResponse(HttpStatus.PRECONDITION_FAILED);

        OperationResult result = employeeService.get(_id);

        if (result.hasErrors())
            errors.add(result.getErrorDetails());

        return result.isSuccess()
                ? okResponse(result)
                : badResponse(result);
    }

    @CrossOrigin(origins = "https://localhost:3000", maxAge = 3600)
    @RequestMapping(value = "/employee", method = RequestMethod.PUT)
    public ResponseEntity<String> putEmployee(@RequestBody ReqEmployeeModel updEmployee) {
        Set<Long> subs = RestApiUtils.split2SetLong(updEmployee.subordinates());
        Long employeeId = RestApiUtils.parseLong(updEmployee.id());
        Long supervisorId = RestApiUtils.parseLong(updEmployee.supervisor());

        errors = new ArrayList<>();

        if (TextUtils.isBlank(updEmployee.id()))
            errors.add(NO_PARAM_VALUE.getErrorText().formatted("id"));
        else if (!updEmployee.id().matches("\\d+"))
            errors.add(BAD_PARAM.getErrorText().formatted("id", updEmployee.id()));
        else if (Objects.equals(employeeId, supervisorId))
            errors.add(ValueErrors.SUPERVISOR_ID_SAME_WITH_EMPLOYEE_ID.getErrorText());

        if (subs.contains(employeeId))
            errors.add(ValueErrors.EMPLOYEE_ID_IN_SUBS.getErrorText());

        if (subs.contains(supervisorId))
            errors.add(ValueErrors.SUPERVISOR_ID_IN_SUBS.getErrorText());

        if (TextUtils.isBlank(updEmployee.firstName()))
            errors.add(NO_PARAM_VALUE.getErrorText().formatted("firstName"));
        if (TextUtils.isBlank(updEmployee.lastName()))
            errors.add(NO_PARAM_VALUE.getErrorText().formatted("lastName"));

        if (TextUtils.isNotBlank(updEmployee.supervisor()) && !updEmployee.supervisor().matches("\\d+"))
            errors.add(BAD_PARAM.getErrorText().formatted("supervisor", updEmployee.supervisor()));

        if (!errors.isEmpty())
            return badResponse(HttpStatus.PRECONDITION_FAILED);

        OperationResult result = employeeService.modify(
                RestApiUtils.parseLong(updEmployee.id()),
                updEmployee.firstName(),
                updEmployee.lastName(),
                updEmployee.position(),
                RestApiUtils.parseLong(updEmployee.supervisor()),
                // not sent -> keep the current subordinates
                updEmployee.subordinates() == null ? null : subs);

        if (result.hasErrors())
            errors.add(result.getErrorDetails());

        return result.isSuccess()
                ? okResponse(result)
                : badResponse(result);
    }

    @CrossOrigin(origins = "https://localhost:3000", maxAge = 3600)
    @RequestMapping(value = "/employee", method = RequestMethod.POST)
    public ResponseEntity<String> postEmployee(@RequestBody ReqEmployeeModel newEmployee) {
        errors = new ArrayList<>();

        if (TextUtils.isBlank(newEmployee.firstName()))
            errors.add(NO_PARAM_VALUE.getErrorText().formatted("firstName"));
        if (TextUtils.isBlank(newEmployee.lastName()))
            errors.add(NO_PARAM_VALUE.getErrorText().formatted("lastName"));

        if (!errors.isEmpty())
            return badResponse(HttpStatus.PRECONDITION_FAILED);

        Long supervisor = Objects.isNull(newEmployee.supervisor()) || !newEmployee.supervisor().matches("\\d+")
                ? null : Long.parseLong(newEmployee.supervisor());

        OperationResult result = employeeService.add(
                newEmployee.firstName(), newEmployee.lastName(),
                newEmployee.position(),  supervisor);

        if (result.hasErrors())
            errors.add(result.getErrorDetails());

        return errors.isEmpty() && !result.getResultList().isEmpty()
                ? ResponseEntity.ok(new JSONObject().put("id", result.getResultList().getFirst().id()).toString())
                : badResponse(HttpStatus.NOT_FOUND);
    }

    @CrossOrigin(origins = "https://localhost:3000", maxAge = 3600)
    @RequestMapping(value = "/employee", method = RequestMethod.DELETE)
    public ResponseEntity<String> delEmployee(@RequestParam(value = "id") String id) {
        errors = new ArrayList<>();


        if (id == null)
            errors.add(NO_PARAM.getErrorText().formatted("id"));
        else if (!id.matches("\\d+"))
            errors.add(BAD_PARAM.getErrorText().formatted("id", id));

        if (!errors.isEmpty())
            return badResponse(HttpStatus.PRECONDITION_FAILED);

        long[] _id = RestApiUtils.getLongParamsAsArray(id, true);

        OperationResult result = employeeService.del(_id[0]);
        if (result.hasErrors())
            errors.add(result.getErrorDetails());

        return result.isSuccess()
                ? ResponseEntity.ok(new JSONObject().put("result", "User with id '%d' was deleted".formatted(_id[0])).toString())
                : badResponse(result);
    }

    @CrossOrigin(origins = "https://localhost:3000", maxAge = 3600)
    @RequestMapping(value = "/employee/list", method = RequestMethod.GET)
    public ResponseEntity<String> getEmployeesList(@RequestParam(value = "ids") String ids) {
        errors = new ArrayList<>();
        Set<Long> _ids = RestApiUtils.split2SetLong(ids);

        if (ids == null)
            errors.add(NO_PARAM.getErrorText().formatted("ids"));
        else if (!ids.matches("(\\d+,?)+"))
            errors.add(BAD_PARAM.getErrorText().formatted("ids", ids));
        else if (_ids.isEmpty())
            errors.add(NO_PARAM_VALUE.getErrorText().formatted("ids"));

        if (!errors.isEmpty())
            return badResponse(HttpStatus.PRECONDITION_FAILED);

        OperationResult result = employeeService.getList(_ids);

        if (result.hasErrors())
            errors.add(result.getErrorDetails());

        return result.isSuccess()
                ? okResponse(result)
                : badResponse(result);
    }

    @CrossOrigin(origins = "https://localhost:3000", maxAge = 3600)
    @RequestMapping(value = "/employee/page", method = RequestMethod.GET)
    public ResponseEntity<String> getEmployeesPage(@RequestParam(value = "p") String p, @RequestParam(value = "lim") String lim) {
        errors = new ArrayList<>();
        Long page = null;
        Long limit = null;

        if (TextUtils.isBlank(p))
            errors.add(NO_PARAM.getErrorText().formatted("p"));
        else if (!p.matches("\\d+"))
            errors.add(RestApiErrors.BAD_PARAM.getErrorText().formatted("p", p));
        else
            page = Long.parseLong(p);

        if (TextUtils.isBlank(lim))
            errors.add(NO_PARAM.getErrorText().formatted("lim"));
        else if (!lim.matches("\\d+"))
            errors.add(RestApiErrors.BAD_PARAM.getErrorText().formatted("lim", lim));
        else
            limit = Long.parseLong(lim);

        if (page == null || limit == null)
            return badResponse(HttpStatus.PRECONDITION_FAILED);

        OperationResult result = employeeService.get(page, limit);
        if (result.hasErrors())
            errors.add(result.getErrorDetails());

        return result.isSuccess()
                ? okResponse(result)
                : badResponse(result);
    }

    @CrossOrigin(origins = "https://localhost:3000", maxAge = 3600)
    @RequestMapping(value = "/employee/total", method = RequestMethod.GET)
    public ResponseEntity<String> getTotal() {
        Long result = employeeService.getTotal();
        return result != null && result >= 0
                ? ResponseEntity.ok().body(new JSONObject().put("total", result).toString())
                : badResponse(HttpStatus.NOT_FOUND);
    }

    @CrossOrigin(origins = "https://localhost:3000", maxAge = 3600)
    @RequestMapping(value = "/employee/supervisors", method = RequestMethod.GET)
    public ResponseEntity<String> getPossibleSupervisors(@RequestParam(value = "id") String id) {
        Long _id = RestApiUtils.parseLong(id);

        errors = new ArrayList<>();
        OperationResult result = employeeService.getPossibleSupervisors(_id);

        return result.isSuccess() && !result.getResultList().isEmpty()
                ? okResponse(result)
                : badResponse(HttpStatus.NOT_FOUND);
    }

    private ResponseEntity<String> badResponse(HttpStatus status) {
        return ResponseEntity.status(status).body(new JSONObject().put("errors", new JSONArray(errors)).toString());
    }

    private ResponseEntity<String> badResponse(OperationResult result) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(JsonUtils.operationResultToJson(result, errors).toString());
    }

    private ResponseEntity<String> okResponse(OperationResult result) {
        return ResponseEntity.ok().body(JsonUtils.operationResultToJson(result, errors).toString());
    }

}
