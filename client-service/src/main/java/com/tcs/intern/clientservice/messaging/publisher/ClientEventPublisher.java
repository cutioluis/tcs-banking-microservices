package com.tcs.intern.clientservice.messaging.publisher;

import com.tcs.intern.clientservice.messaging.event.ClientCreatedEvent;
import com.tcs.intern.clientservice.messaging.event.ClientDeletedEvent;
import com.tcs.intern.clientservice.messaging.event.ClientUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Publicador de eventos de dominio hacia RabbitMQ.
 * Cada operación sobre un Cliente genera un evento en el exchange correspondiente.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ClientEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-keys.client-created}")
    private String createdKey;

    @Value("${app.rabbitmq.routing-keys.client-updated}")
    private String updatedKey;

    @Value("${app.rabbitmq.routing-keys.client-deleted}")
    private String deletedKey;

    /**
     * Publica un evento de cliente creado.
     *
     * @param event datos del cliente recién creado
     */
    public void publishClientCreated(ClientCreatedEvent event) {
        rabbitTemplate.convertAndSend(exchange, createdKey, event);
        log.info("Event published [ClientCreated] clientId={}", event.getClientId());
    }

    /**
     * Publica un evento de cliente actualizado.
     *
     * @param event datos del cliente actualizado
     */
    public void publishClientUpdated(ClientUpdatedEvent event) {
        rabbitTemplate.convertAndSend(exchange, updatedKey, event);
        log.info("Event published [ClientUpdated] clientId={}", event.getClientId());
    }

    /**
     * Publica un evento de cliente eliminado (soft delete).
     *
     * @param event datos del cliente desactivado
     */
    public void publishClientDeleted(ClientDeletedEvent event) {
        rabbitTemplate.convertAndSend(exchange, deletedKey, event);
        log.info("Event published [ClientDeleted] clientId={}", event.getClientId());
    }
}
