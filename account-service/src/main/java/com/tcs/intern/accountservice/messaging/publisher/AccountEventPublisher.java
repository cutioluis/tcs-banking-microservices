package com.tcs.intern.accountservice.messaging.publisher;

import com.tcs.intern.accountservice.entity.Account;
import com.tcs.intern.accountservice.messaging.event.AccountCreatedEvent;
import com.tcs.intern.accountservice.messaging.event.AccountDeletedEvent;
import com.tcs.intern.accountservice.messaging.event.AccountUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Publica eventos de cuentas al exchange de RabbitMQ.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class AccountEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-keys.account-created}")
    private String accountCreatedKey;

    @Value("${app.rabbitmq.routing-keys.account-updated}")
    private String accountUpdatedKey;

    @Value("${app.rabbitmq.routing-keys.account-deleted}")
    private String accountDeletedKey;

    public void publishAccountCreated(Account account) {
        AccountCreatedEvent event = AccountCreatedEvent.builder()
                .accountId(account.getAccountId())
                .accountNumber(account.getAccountNumber())
                .clientId(account.getClientId())
                .accountType(account.getAccountType())
                .initialBalance(account.getInitialBalance())
                .status(account.getStatus())
                .build();

        publish(accountCreatedKey, event, "AccountCreatedEvent");
    }

    public void publishAccountUpdated(Account account) {
        AccountUpdatedEvent event = AccountUpdatedEvent.builder()
                .accountId(account.getAccountId())
                .clientId(account.getClientId())
                .status(account.getStatus())
                .build();

        publish(accountUpdatedKey, event, "AccountUpdatedEvent");
    }

    public void publishAccountDeleted(Account account) {
        AccountDeletedEvent event = AccountDeletedEvent.builder()
                .accountId(account.getAccountId())
                .clientId(account.getClientId())
                .build();

        publish(accountDeletedKey, event, "AccountDeletedEvent");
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
