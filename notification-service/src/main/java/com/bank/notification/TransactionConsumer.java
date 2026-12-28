package com.bank.notification;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TransactionConsumer {

    private final NotificationSender sender;

    public TransactionConsumer(NotificationSender sender) {
        this.sender = sender;
    }

    @KafkaListener(topics = "transaction-events")
    public void consume(TransactionEvent event) {
        sender.send(event);
    }
}
