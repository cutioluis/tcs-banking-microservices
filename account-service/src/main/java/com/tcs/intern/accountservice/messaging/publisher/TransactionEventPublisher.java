package com.tcs.intern.accountservice.messaging.publisher;

import com.tcs.intern.accountservice.entity.Transaction;
import com.tcs.intern.accountservice.messaging.event.TransactionCompletedEvent;
import com.tcs.intern.accountservice.messaging.event.TransactionReversedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Publica eventos de transacciones al exchange de RabbitMQ.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class TransactionEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-keys.transaction-completed}")
    private String transactionCompletedKey;

    @Value("${app.rabbitmq.routing-keys.transaction-reversed}")
    private String transactionReversedKey;

    public void publishTransactionCompleted(Transaction transaction) {
        TransactionCompletedEvent event = TransactionCompletedEvent.builder()
                .transactionId(transaction.getTransactionId())
                .accountId(transaction.getAccount().getAccountId())
                .transactionType(transaction.getTransactionType())
                .amount(transaction.getAmount())
                .balanceAfter(transaction.getBalanceAfter())
                .transactionDate(transaction.getTransactionDate())
                .build();

        publish(transactionCompletedKey, event, "TransactionCompletedEvent");
    }

    public void publishTransactionReversed(Transaction reversalTx, UUID originalTransactionId) {
        TransactionReversedEvent event = TransactionReversedEvent.builder()
                .reversalTransactionId(reversalTx.getTransactionId())
                .originalTransactionId(originalTransactionId)
                .accountId(reversalTx.getAccount().getAccountId())
                .reversalType(reversalTx.getTransactionType())
                .amount(reversalTx.getAmount())
                .balanceAfter(reversalTx.getBalanceAfter())
                .build();

        publish(transactionReversedKey, event, "TransactionReversedEvent");
    }

    private void publish(String routingKey, Object event, String eventName) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
            log.info("Published {}: {}", eventName, event);
        } catch (Exception ex) {
            log.error("Failed to publish {}: {}", eventName, ex.getMessage());
        }
    }
}
