package com.shema.supplier_management_module_assessment.service;

import com.shema.supplier_management_module_assessment.dtos.SupplierDto;
import com.shema.supplier_management_module_assessment.entity.Supplier;
import com.shema.supplier_management_module_assessment.eventPublisher.SupplierKafkaProducer;
import com.shema.supplier_management_module_assessment.exception.EmailAlreadyExistsException;
import com.shema.supplier_management_module_assessment.exception.SupplierNotFoundException;
import com.shema.supplier_management_module_assessment.repository.SupplierRepository;
import com.shema.supplier_management_module_assessment.services.SupplierServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SupplierServiceImplTest {

    @Mock
    private SupplierRepository repository;

    @Mock
    private SupplierKafkaProducer kafkaProducer;


    @InjectMocks
    private SupplierServiceImpl service;

    private Supplier supplier;
    private SupplierDto.Request request;

    @BeforeEach
    void setUp() {
        Instant now = Instant.now();
        supplier = new Supplier(1L, "Acme Corp", "acme@example.com", "+1234567890",
                "123 Main St", "John Doe", now, now);

        request = new SupplierDto.Request();
        request.setName("Acme Corp");
        request.setEmail("acme@example.com");
        request.setPhone("+1234567890");
        request.setAddress("123 Main St");
        request.setContactPerson("John Doe");
    }

    @Test
    void addSupplier_success() {
        when(repository.existsByEmail(request.getEmail())).thenReturn(false);
        when(repository.save(any(Supplier.class))).thenReturn(supplier);

        SupplierDto.Response response = service.addSupplier(request);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("Acme Corp");
        assertThat(response.getEmail()).isEqualTo("acme@example.com");
        verify(kafkaProducer).publishEvent(argThat(e -> e.getEventType().equals("SUPPLIER_CREATED")));
    }

    @Test
    void addSupplier_emailAlreadyExists_throwsException() {
        when(repository.existsByEmail(request.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> service.addSupplier(request))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("acme@example.com");

        verify(repository, never()).save(any());
        verify(kafkaProducer, never()).publishEvent(any());
    }

    @Test
    void updateSupplier_success() {
        when(repository.findById(1L)).thenReturn(Optional.of(supplier));
        when(repository.existsByEmailAndIdNot(request.getEmail(), 1L)).thenReturn(false);
        when(repository.save(any(Supplier.class))).thenReturn(supplier);

        SupplierDto.Response response = service.updateSupplier(1L, request);

        assertThat(response.getName()).isEqualTo("Acme Corp");
        verify(kafkaProducer).publishEvent(argThat(e -> e.getEventType().equals("SUPPLIER_UPDATED")));
    }

    @Test
    void updateSupplier_notFound_throwsException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateSupplier(99L, request))
                .isInstanceOf(SupplierNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void updateSupplier_emailTakenByAnotherSupplier_throwsException() {
        when(repository.findById(1L)).thenReturn(Optional.of(supplier));
        when(repository.existsByEmailAndIdNot(request.getEmail(), 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.updateSupplier(1L, request))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void getSupplier_success() {
        when(repository.findById(1L)).thenReturn(Optional.of(supplier));

        SupplierDto.Response response = service.getSupplier(1L);

        assertThat(response.getEmail()).isEqualTo("acme@example.com");
        verify(kafkaProducer).publishEvent(argThat(e -> e.getEventType().equals("SUPPLIER_RETRIEVED")));
    }

    @Test
    void getSupplier_notFound_throwsException() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getSupplier(42L))
                .isInstanceOf(SupplierNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void deleteSupplier_success() {
        when(repository.findById(1L)).thenReturn(Optional.of(supplier));

        service.deleteSupplier(1L);

        verify(repository).delete(supplier);
        verify(kafkaProducer).publishEvent(argThat(e -> e.getEventType().equals("SUPPLIER_DELETED")));
    }

    @Test
    void deleteSupplier_notFound_throwsException() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteSupplier(5L))
                .isInstanceOf(SupplierNotFoundException.class)
                .hasMessageContaining("5");

        verify(repository, never()).delete(any());
    }
}