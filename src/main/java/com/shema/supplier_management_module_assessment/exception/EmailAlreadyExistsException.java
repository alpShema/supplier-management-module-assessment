package com.shema.supplier_management_module_assessment.exception;

public class EmailAlreadyExistsException extends RuntimeException {
    public EmailAlreadyExistsException(String email) {
        super("A supplier with email '" + email + "' already exists");
    }
}