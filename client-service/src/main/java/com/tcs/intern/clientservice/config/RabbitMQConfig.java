package com.tcs.intern.clientservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de RabbitMQ: exchange, queues, bindings y conversión de mensajes a JSON.
 * Cada cola principal tiene una Dead Letter Queue (DLQ) para mensajes fallidos.
 * @author TCS Intern
 * @version 1.0
 */
@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.queues.client-created}")
    private String createdQueue;

    @Value("${app.rabbitmq.queues.client-updated}")
    private String updatedQueue;

    @Value("${app.rabbitmq.queues.client-deleted}")
    private String deletedQueue;

    @Value("${app.rabbitmq.routing-keys.client-created}")
    private String createdKey;

    @Value("${app.rabbitmq.routing-keys.client-updated}")
    private String updatedKey;

    @Value("${app.rabbitmq.routing-keys.client-deleted}")
    private String deletedKey;

    // ─── Main Exchange ──────────────────────────────────────────────────────

    @Bean
    public TopicExchange clientServiceExchange() {
        return ExchangeBuilder.topicExchange(exchange).durable(true).build();
    }

    // ─── Dead Letter Exchange ───────────────────────────────────────────────

    @Bean
    public DirectExchange deadLetterExchange() {
        return ExchangeBuilder.directExchange(exchange + ".dlx").durable(true).build();
    }

    // ─── Main Queues (con DLX configurado) ─────────────────────────────────

    @Bean
    public Queue clientCreatedQueue() {
        return QueueBuilder.durable(createdQueue)
                .withArgument("x-dead-letter-exchange", exchange + ".dlx")
                .withArgument("x-dead-letter-routing-key", createdQueue + ".dlq")
                .build();
    }

    @Bean
    public Queue clientUpdatedQueue() {
        return QueueBuilder.durable(updatedQueue)
                .withArgument("x-dead-letter-exchange", exchange + ".dlx")
                .withArgument("x-dead-letter-routing-key", updatedQueue + ".dlq")
                .build();
    }

    @Bean
    public Queue clientDeletedQueue() {
        return QueueBuilder.durable(deletedQueue)
                .withArgument("x-dead-letter-exchange", exchange + ".dlx")
                .withArgument("x-dead-letter-routing-key", deletedQueue + ".dlq")
                .build();
    }

    // ─── Dead Letter Queues ─────────────────────────────────────────────────

    @Bean
    public Queue clientCreatedDLQ() {
        return QueueBuilder.durable(createdQueue + ".dlq").build();
    }

    @Bean
    public Queue clientUpdatedDLQ() {
        return QueueBuilder.durable(updatedQueue + ".dlq").build();
    }

    @Bean
    public Queue clientDeletedDLQ() {
        return QueueBuilder.durable(deletedQueue + ".dlq").build();
    }

    // ─── Main Bindings ──────────────────────────────────────────────────────

    @Bean
    public Binding bindingCreated(Queue clientCreatedQueue, TopicExchange clientServiceExchange) {
        return BindingBuilder.bind(clientCreatedQueue).to(clientServiceExchange).with(createdKey);
    }

    @Bean
    public Binding bindingUpdated(Queue clientUpdatedQueue, TopicExchange clientServiceExchange) {
        return BindingBuilder.bind(clientUpdatedQueue).to(clientServiceExchange).with(updatedKey);
    }

    @Bean
    public Binding bindingDeleted(Queue clientDeletedQueue, TopicExchange clientServiceExchange) {
        return BindingBuilder.bind(clientDeletedQueue).to(clientServiceExchange).with(deletedKey);
    }

    // ─── DLQ Bindings ───────────────────────────────────────────────────────

    @Bean
    public Binding bindingCreatedDLQ(Queue clientCreatedDLQ, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(clientCreatedDLQ).to(deadLetterExchange).with(createdQueue + ".dlq");
    }

    @Bean
    public Binding bindingUpdatedDLQ(Queue clientUpdatedDLQ, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(clientUpdatedDLQ).to(deadLetterExchange).with(updatedQueue + ".dlq");
    }

    @Bean
    public Binding bindingDeletedDLQ(Queue clientDeletedDLQ, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(clientDeletedDLQ).to(deadLetterExchange).with(deletedQueue + ".dlq");
    }

    // ─── Serialización JSON ──────────────────────────────────────────────────

    /** Convierte los mensajes a JSON automáticamente. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /** RabbitTemplate configurado con el converter JSON. */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}
