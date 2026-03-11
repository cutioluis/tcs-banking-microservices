package com.tcs.intern.accountservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de RabbitMQ para account-service.
 * <ul>
 *   <li>Exchange propio para publicar eventos de cuentas/transacciones.</li>
 *   <li>Queues para consumir eventos del client-service.</li>
 *   <li>DLQ (Dead Letter Queue) para mensajes fallidos.</li>
 * </ul>
 *
 * @author TCS Intern
 * @version 1.0
 */
@Configuration
@ConditionalOnProperty(name = "app.rabbitmq.enabled", havingValue = "true", matchIfMissing = true)
public class RabbitMQConfig {

    // ─── Account-service exchange (publisher
    @Value("${app.rabbitmq.exchange}")
    private String accountExchange;

    // ─── Account event routing keys
    @Value("${app.rabbitmq.routing-keys.account-created}")
    private String accountCreatedKey;

    @Value("${app.rabbitmq.routing-keys.account-updated}")
    private String accountUpdatedKey;

    @Value("${app.rabbitmq.routing-keys.account-deleted}")
    private String accountDeletedKey;

    @Value("${app.rabbitmq.routing-keys.transaction-completed}")
    private String transactionCompletedKey;

    @Value("${app.rabbitmq.routing-keys.transaction-reversed}")
    private String transactionReversedKey;

    // ─── Account event queues
    @Value("${app.rabbitmq.queues.account-created}")
    private String accountCreatedQueue;

    @Value("${app.rabbitmq.queues.account-updated}")
    private String accountUpdatedQueue;

    @Value("${app.rabbitmq.queues.account-deleted}")
    private String accountDeletedQueue;

    @Value("${app.rabbitmq.queues.transaction-completed}")
    private String transactionCompletedQueue;

    @Value("${app.rabbitmq.queues.transaction-reversed}")
    private String transactionReversedQueue;

    // Client-service event queues (consumer)
    @Value("${app.rabbitmq.client-queues.client-created}")
    private String clientCreatedQueue;

    @Value("${app.rabbitmq.client-queues.client-updated}")
    private String clientUpdatedQueue;

    @Value("${app.rabbitmq.client-queues.client-deleted}")
    private String clientDeletedQueue;

    // Account-service exchange

    @Bean
    public TopicExchange accountServiceExchange() {
        return ExchangeBuilder.topicExchange(accountExchange).durable(true).build();
    }

    @Bean
    public DirectExchange accountDeadLetterExchange() {
        return ExchangeBuilder.directExchange(accountExchange + ".dlx").durable(true).build();
    }

    // Account/Transaction queues (with DLX)

    @Bean
    public Queue accountCreatedQueue() {
        return buildDurableQueue(accountCreatedQueue, accountExchange);
    }

    @Bean
    public Queue accountUpdatedQueue() {
        return buildDurableQueue(accountUpdatedQueue, accountExchange);
    }

    @Bean
    public Queue accountDeletedQueue() {
        return buildDurableQueue(accountDeletedQueue, accountExchange);
    }

    @Bean
    public Queue transactionCompletedQueue() {
        return buildDurableQueue(transactionCompletedQueue, accountExchange);
    }

    @Bean
    public Queue transactionReversedQueue() {
        return buildDurableQueue(transactionReversedQueue, accountExchange);
    }

    // DLQs

    @Bean public Queue accountCreatedDLQ()       { return QueueBuilder.durable(accountCreatedQueue + ".dlq").build(); }
    @Bean public Queue accountUpdatedDLQ()       { return QueueBuilder.durable(accountUpdatedQueue + ".dlq").build(); }
    @Bean public Queue accountDeletedDLQ()       { return QueueBuilder.durable(accountDeletedQueue + ".dlq").build(); }
    @Bean public Queue transactionCompletedDLQ() { return QueueBuilder.durable(transactionCompletedQueue + ".dlq").build(); }
    @Bean public Queue transactionReversedDLQ()  { return QueueBuilder.durable(transactionReversedQueue + ".dlq").build(); }

    //  Main Bindings

    @Bean
    public Binding bindingAccountCreated(Queue accountCreatedQueue, TopicExchange accountServiceExchange) {
        return BindingBuilder.bind(accountCreatedQueue).to(accountServiceExchange).with(accountCreatedKey);
    }

    @Bean
    public Binding bindingAccountUpdated(Queue accountUpdatedQueue, TopicExchange accountServiceExchange) {
        return BindingBuilder.bind(accountUpdatedQueue).to(accountServiceExchange).with(accountUpdatedKey);
    }

    @Bean
    public Binding bindingAccountDeleted(Queue accountDeletedQueue, TopicExchange accountServiceExchange) {
        return BindingBuilder.bind(accountDeletedQueue).to(accountServiceExchange).with(accountDeletedKey);
    }

    @Bean
    public Binding bindingTransactionCompleted(Queue transactionCompletedQueue, TopicExchange accountServiceExchange) {
        return BindingBuilder.bind(transactionCompletedQueue).to(accountServiceExchange).with(transactionCompletedKey);
    }

    @Bean
    public Binding bindingTransactionReversed(Queue transactionReversedQueue, TopicExchange accountServiceExchange) {
        return BindingBuilder.bind(transactionReversedQueue).to(accountServiceExchange).with(transactionReversedKey);
    }

    // DLQ Bindings

    @Bean
    public Binding bindingAccountCreatedDLQ(Queue accountCreatedDLQ, DirectExchange accountDeadLetterExchange) {
        return BindingBuilder.bind(accountCreatedDLQ).to(accountDeadLetterExchange).with(accountCreatedQueue + ".dlq");
    }

    @Bean
    public Binding bindingAccountUpdatedDLQ(Queue accountUpdatedDLQ, DirectExchange accountDeadLetterExchange) {
        return BindingBuilder.bind(accountUpdatedDLQ).to(accountDeadLetterExchange).with(accountUpdatedQueue + ".dlq");
    }

    @Bean
    public Binding bindingAccountDeletedDLQ(Queue accountDeletedDLQ, DirectExchange accountDeadLetterExchange) {
        return BindingBuilder.bind(accountDeletedDLQ).to(accountDeadLetterExchange).with(accountDeletedQueue + ".dlq");
    }

    @Bean
    public Binding bindingTransactionCompletedDLQ(Queue transactionCompletedDLQ, DirectExchange accountDeadLetterExchange) {
        return BindingBuilder.bind(transactionCompletedDLQ).to(accountDeadLetterExchange).with(transactionCompletedQueue + ".dlq");
    }

    @Bean
    public Binding bindingTransactionReversedDLQ(Queue transactionReversedDLQ, DirectExchange accountDeadLetterExchange) {
        return BindingBuilder.bind(transactionReversedDLQ).to(accountDeadLetterExchange).with(transactionReversedQueue + ".dlq");
    }

    // Client-service consumer queues (already created by client-service)

    @Bean
    public Queue clientCreatedConsumerQueue() {
        return QueueBuilder.durable(clientCreatedQueue).build();
    }

    @Bean
    public Queue clientUpdatedConsumerQueue() {
        return QueueBuilder.durable(clientUpdatedQueue).build();
    }

    @Bean
    public Queue clientDeletedConsumerQueue() {
        return QueueBuilder.durable(clientDeletedQueue).build();
    }

    //  Serialización JSON

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }

    // Helper

    private Queue buildDurableQueue(String queueName, String exchange) {
        return QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", exchange + ".dlx")
                .withArgument("x-dead-letter-routing-key", queueName + ".dlq")
                .build();
    }
}
