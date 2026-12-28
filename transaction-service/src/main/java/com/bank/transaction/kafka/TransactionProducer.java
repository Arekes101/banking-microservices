package com.bank.transaction.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class TransactionProducer {

    public static final String TOPIC = "transaction-events";
    private static final Logger log = LoggerFactory.getLogger(TransactionProducer.class);

    private final KafkaTemplate<String, TransactionEvent> kafkaTemplate;

    public TransactionProducer(KafkaTemplate<String, TransactionEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    /** The money has already moved, so a problem with Kafka is logged and does not fail the request. */
    public void send(TransactionEvent event) {
        try {
            kafkaTemplate.send(TOPIC, String.valueOf(event.transactionId()), event).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("Event for transaction {} was not sent", event.transactionId(), error);
                }
            });
        } catch (RuntimeException ex) {
            log.error("Event for transaction {} was not sent", event.transactionId(), ex);
        }
    }
}
