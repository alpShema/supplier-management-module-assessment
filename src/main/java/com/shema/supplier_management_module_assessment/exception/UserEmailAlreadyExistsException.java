package com.shema.supplier_management_module_assessment.exception;

public class UserEmailAlreadyExistsException extends RuntimeException {
    public UserEmailAlreadyExistsException(String email) {
        super("An account with email '" + email + "' already exists");
    }
}