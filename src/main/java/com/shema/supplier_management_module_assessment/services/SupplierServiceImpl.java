package com.shema.supplier_management_module_assessment.services;

import com.shema.supplier_management_module_assessment.dtos.SupplierDto;
import com.shema.supplier_management_module_assessment.entity.Supplier;
import com.shema.supplier_management_module_assessment.eventModel.SupplierEvent;
import com.shema.supplier_management_module_assessment.eventPublisher.SupplierKafkaProducer;
import com.shema.supplier_management_module_assessment.exception.EmailAlreadyExistsException;
import com.shema.supplier_management_module_assessment.exception.SupplierNotFoundException;
import com.shema.supplier_management_module_assessment.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupplierServiceImpl implements SupplierService {

    private final SupplierRepository repository;
    private final SupplierKafkaProducer kafkaProducer;

    public SupplierServiceImpl(SupplierRepository repository, SupplierKafkaProducer kafkaProducer) {
        this.repository = repository;
        this.kafkaProducer = kafkaProducer;
    }

    @Override
    @Transactional
    public SupplierDto.Response addSupplier(SupplierDto.Request request) {
        if (repository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException(request.getEmail());
        }
        Supplier supplier = new Supplier();
        mapRequestToEntity(request, supplier);
        Supplier saved = repository.save(supplier);
        kafkaProducer.publishEvent(new SupplierEvent("SUPPLIER_CREATED", saved.getId(), saved.getName(), saved.getEmail()));
        return toResponse(saved);
    }

    @Override
    @Transactional
    public SupplierDto.Response updateSupplier(Long id, SupplierDto.Request request) {
        Supplier supplier = repository.findById(id)
                .orElseThrow(() -> new SupplierNotFoundException(id));
        if (repository.existsByEmailAndIdNot(request.getEmail(), id)) {
            throw new EmailAlreadyExistsException(request.getEmail());
        }
        mapRequestToEntity(request, supplier);
        Supplier updated = repository.save(supplier);
        kafkaProducer.publishEvent(new SupplierEvent("SUPPLIER_UPDATED", updated.getId(), updated.getName(), updated.getEmail()));
        return toResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierDto.Response getSupplier(Long id) {
        Supplier supplier = repository.findById(id)
                .orElseThrow(() -> new SupplierNotFoundException(id));
        kafkaProducer.publishEvent(new SupplierEvent("SUPPLIER_RETRIEVED", supplier.getId(), supplier.getName(), supplier.getEmail()));
        return toResponse(supplier);
    }

    @Override
    @Transactional
    public void deleteSupplier(Long id) {
        Supplier supplier = repository.findById(id)
                .orElseThrow(() -> new SupplierNotFoundException(id));
        repository.delete(supplier);
        kafkaProducer.publishEvent(new SupplierEvent("SUPPLIER_DELETED", supplier.getId(), supplier.getName(), supplier.getEmail()));
    }

    private void mapRequestToEntity(SupplierDto.Request request, Supplier supplier) {
        supplier.setName(request.getName());
        supplier.setEmail(request.getEmail());
        supplier.setPhone(request.getPhone());
        supplier.setAddress(request.getAddress());
        supplier.setContactPerson(request.getContactPerson());
    }

    private SupplierDto.Response toResponse(Supplier supplier) {
        return new SupplierDto.Response(
                supplier.getId(),
                supplier.getName(),
                supplier.getEmail(),
                supplier.getPhone(),
                supplier.getAddress(),
                supplier.getContactPerson(),
                supplier.getCreatedAt(),
                supplier.getUpdatedAt()
        );
    }
}