package com.itgnostic.test4sandbox.web.api.rest.model;

public record RespEmployeeModel(
        String id,
        String firstName,
        String lastName,
        String fullName,
        String position,
        String supervisorFullName,
        String supervisorId,
        String created) {

    private static final RespEmployeeModel EMPTY = new RespEmployeeModel(null, null, null, null, null, null, null, null);

    public static RespEmployeeModel empty() {
        return EMPTY;
    }
}
