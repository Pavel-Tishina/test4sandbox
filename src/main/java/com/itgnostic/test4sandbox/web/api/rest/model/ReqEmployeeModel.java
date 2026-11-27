package com.itgnostic.test4sandbox.web.api.rest.model;

public record ReqEmployeeModel(
        String id,
        String firstName,
        String lastName,
        String position,
        String supervisor,
        String subordinates) {
}
