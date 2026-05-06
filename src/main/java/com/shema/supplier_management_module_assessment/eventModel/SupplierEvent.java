package com.shema.supplier_management_module_assessment.eventModel;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierEvent {

    private String eventType;
    private Long supplierId;
    private String supplierName;
    private String supplierEmail;
    private Instant timestamp;


    public SupplierEvent(String supplierCreated, Long id, String name, String email) {
        this.supplierId = id;
        this.supplierName = name;
        this.supplierEmail = email;
        this.eventType = supplierCreated;
        this.timestamp = Instant.now();
    }
}
