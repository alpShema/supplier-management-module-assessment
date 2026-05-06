package com.shema.supplier_management_module_assessment.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

public class SupplierDto {


    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Request {

        @NotBlank(message = "Supplier name is required")
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        private String name;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        @Pattern(regexp = "^\\+?[0-9\\s\\-().]{7,20}$", message = "Invalid phone number format")
        private String phone;

        @Size(max = 255, message = "Address must not exceed 255 characters")
        private String address;

        @NotBlank(message = "Contact person is required")
        @Size(min = 2, max = 100, message = "Contact person must be between 2 and 100 characters")
        private String contactPerson;

    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Response {

        private Long id;
        private String name;
        private String email;
        private String phone;
        private String address;
        private String contactPerson;
        private Instant createdAt;
        private Instant updatedAt;

    }
}