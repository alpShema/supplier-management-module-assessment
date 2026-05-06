package com.shema.supplier_management_module_assessment.eventPublisher;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shema.supplier_management_module_assessment.eventModel.SupplierEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class SupplierKafkaProducer {

    private static final Logger log = LoggerFactory.getLogger(SupplierKafkaProducer.class);
    private static final String TOPIC = "supplier-events";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public SupplierKafkaProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishEvent(SupplierEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(TOPIC, String.valueOf(event.getSupplierId()), payload);
            log.info("Published Kafka event: {}", payload);
        } catch (Exception e) {
            log.error("Failed to publish Kafka event for supplierId={}: {}", event.getSupplierId(), e.getMessage());
        }
    }
}
