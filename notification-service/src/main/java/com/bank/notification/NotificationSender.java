package com.bank.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Writes notifications to the log. Replace this class to send email or SMS instead. */
@Component
public class NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(NotificationSender.class);

    public void send(TransactionEvent event) {
        log.info("Transaction {}: {} of ₹{} from account {} to account {} is {}", event.transactionId(),
                event.transactionType(), event.amount(), event.fromAccountId(), event.toAccountId(), event.status());
    }
}
