package com.shema.supplier_management_module_assessment.services;

import com.shema.supplier_management_module_assessment.dtos.SupplierDto;

public interface SupplierService {
    SupplierDto.Response addSupplier(SupplierDto.Request request);
    SupplierDto.Response updateSupplier(Long id, SupplierDto.Request request);
    SupplierDto.Response getSupplier(Long id);
    void deleteSupplier(Long id);
}