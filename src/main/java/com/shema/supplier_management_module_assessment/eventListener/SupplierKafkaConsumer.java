package com.shema.supplier_management_module_assessment.eventListener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shema.supplier_management_module_assessment.eventModel.SupplierEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SupplierKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(SupplierKafkaConsumer.class);

    private final ObjectMapper objectMapper;

    public SupplierKafkaConsumer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "supplier-events", groupId = "supplier-group")
    public void consume(String payload) {
        try {
            SupplierEvent event = objectMapper.readValue(payload, SupplierEvent.class);
            log.info("Received Kafka event: type={}, supplierId={}", event.getEventType(), event.getSupplierId());
        } catch (Exception e) {
            log.error("Failed to deserialize Kafka message: {}", payload, e);
        }
    }
}
