package com.shema.supplier_management_module_assessment.eventPublisher;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shema.supplier_management_module_assessment.eventModel.SupplierEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SupplierKafkaProducerTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @InjectMocks
    private SupplierKafkaProducer producer;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        producer = new SupplierKafkaProducer(kafkaTemplate, objectMapper);
    }

    @Test
    void publishEvent_sendsToCorrectTopic() {
        SupplierEvent event = new SupplierEvent("SUPPLIER_CREATED", 1L, "Acme Corp", "acme@example.com");

        producer.publishEvent(event);

        verify(kafkaTemplate).send(eq("supplier-events"), eq("1"), anyString());
    }

    @Test
    void publishEvent_payloadContainsEventFields() throws Exception {
        SupplierEvent event = new SupplierEvent("SUPPLIER_CREATED", 1L, "Acme Corp", "acme@example.com");

        producer.publishEvent(event);

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("supplier-events"), eq("1"), payloadCaptor.capture());

        String payload = payloadCaptor.getValue();
        assertThat(payload).contains("SUPPLIER_CREATED");
        assertThat(payload).contains("Acme Corp");
        assertThat(payload).contains("acme@example.com");
    }

    @Test
    void publishEvent_usesSupplierIdAsKey() {
        SupplierEvent event = new SupplierEvent("SUPPLIER_DELETED", 42L, "Beta Ltd", "beta@example.com");

        producer.publishEvent(event);

        verify(kafkaTemplate).send(eq("supplier-events"), eq("42"), anyString());
    }

    @Test
    void publishEvent_neverThrows_whenSerializationSucceeds() {
        SupplierEvent event = new SupplierEvent("SUPPLIER_UPDATED", 1L, "Acme Corp", "acme@example.com");

        producer.publishEvent(event);

        verify(kafkaTemplate, times(1)).send(anyString(), anyString(), anyString());
    }
}