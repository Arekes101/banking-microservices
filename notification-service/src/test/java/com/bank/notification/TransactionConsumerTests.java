package com.bank.notification;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Map;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@SpringBootTest(properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
@EmbeddedKafka(topics = "transaction-events", partitions = 1)
class TransactionConsumerTests {

    @Autowired
    EmbeddedKafkaBroker broker;
    @MockitoBean
    NotificationSender sender;

    @Test
    void readsEventsAndSkipsBrokenMessages() {
        var factory = new DefaultKafkaProducerFactory<String, String>(Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString()),
                new StringSerializer(), new StringSerializer());
        try {
            var kafka = new KafkaTemplate<>(factory);
            kafka.send("transaction-events", "not json");
            kafka.send("transaction-events", """
                    {"transactionId": 7, "fromAccountId": 1, "toAccountId": 2, "amount": 10.50,
                     "transactionType": "TRANSFER", "status": "SUCCESS", "transactionTime": "2026-01-01T10:00:00"}""");
            kafka.flush();
            verify(sender, timeout(20_000)).send(argThat(event ->
                    event.transactionId() == 7 && event.amount().toString().equals("10.50")));
        } finally {
            factory.destroy();
        }
    }
}
