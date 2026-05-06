package com.shema.supplier_management_module_assessment.eventPublisher;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shema.supplier_management_module_assessment.eventModel.SupplierEvent;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext
@EmbeddedKafka(partitions = 1, topics = {"supplier-events"})
@TestPropertySource(properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.kafka.consumer.group-id=test-group",
        "spring.kafka.consumer.auto-offset-reset=earliest"
})
class SupplierKafkaIntegrationTest {

    @Autowired
    private SupplierKafkaProducer producer;

    @Autowired
    private TestKafkaConsumer testConsumer;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publishEvent_messageIsReceivedByConsumer() throws Exception {
        SupplierEvent event = new SupplierEvent("SUPPLIER_CREATED", 1L, "Acme Corp", "acme@example.com");

        producer.publishEvent(event);

        ConsumerRecord<String, String> received = testConsumer.records.poll(10, TimeUnit.SECONDS);

        assertThat(received).isNotNull();
        assertThat(received.key()).isEqualTo("1");

        SupplierEvent deserialized = objectMapper.readValue(received.value(), SupplierEvent.class);
        assertThat(deserialized.getEventType()).isEqualTo("SUPPLIER_CREATED");
        assertThat(deserialized.getSupplierId()).isEqualTo(1L);
        assertThat(deserialized.getSupplierName()).isEqualTo("Acme Corp");
        assertThat(deserialized.getSupplierEmail()).isEqualTo("acme@example.com");
    }

    @Test
    void publishEvent_keyMatchesSupplierId() throws Exception {
        SupplierEvent event = new SupplierEvent("SUPPLIER_UPDATED", 99L, "Beta Ltd", "beta@example.com");

        producer.publishEvent(event);

        ConsumerRecord<String, String> received = testConsumer.records.poll(10, TimeUnit.SECONDS);

        assertThat(received).isNotNull();
        assertThat(received.key()).isEqualTo("99");
    }

    static class TestKafkaConsumer {

        final BlockingQueue<ConsumerRecord<String, String>> records = new LinkedBlockingQueue<>();

        @KafkaListener(topics = "supplier-events", groupId = "test-group")
        void consume(ConsumerRecord<String, String> record) {
            records.add(record);
        }
    }

    @TestConfiguration
    static class TestConfig {
        @Bean
        TestKafkaConsumer testKafkaConsumer() {
            return new TestKafkaConsumer();
        }
    }
}