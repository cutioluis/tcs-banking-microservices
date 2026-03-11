package com.tcs.intern.accountservice.messaging.listener;

import com.tcs.intern.accountservice.entity.Account;
import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.messaging.event.ClientDeletedEvent;
import com.tcs.intern.accountservice.messaging.event.ClientUpdatedEvent;
import com.tcs.intern.accountservice.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Listener que consume eventos del client-service vía RabbitMQ.
 *
 * <ul>
 *   <li>{@code client.deleted} → marca todas las cuentas del cliente como INACTIVE.</li>
 *   <li>{@code client.updated} → registra en log (extensible a invalidar caché).</li>
 * </ul>
 *
 * @author TCS Intern
 * @version 1.0
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class ClientEventListener {

    private final AccountRepository accountRepository;

    /**
     * Cuando un cliente es eliminado, marca todas sus cuentas como INACTIVE.
     */
    @RabbitListener(queues = "${app.rabbitmq.client-queues.client-deleted}")
    @Transactional
    public void handleClientDeleted(ClientDeletedEvent event) {
        log.info("Received ClientDeletedEvent for clientId: {}", event.getClientId());

        try {
            List<Account> accounts = accountRepository.findAllByClientId(event.getClientId());

            accounts.forEach(account -> {
                account.setStatus(AccountStatus.INACTIVE);
                accountRepository.save(account);
            });

            log.info("Marked {} accounts as INACTIVE for clientId: {}", accounts.size(), event.getClientId());
        } catch (Exception ex) {
            log.error("Error processing ClientDeletedEvent for clientId: {}", event.getClientId(), ex);
            throw new RuntimeException("Failed to process ClientDeletedEvent", ex);
        }
    }

    /**
     * Cuando un cliente es actualizado, se registra el evento (extensible a cache invalidation).
     */
    @RabbitListener(queues = "${app.rabbitmq.client-queues.client-updated}")
    public void handleClientUpdated(ClientUpdatedEvent event) {
        log.info("Received ClientUpdatedEvent for clientId: {}", event.getClientId());
    }
}
