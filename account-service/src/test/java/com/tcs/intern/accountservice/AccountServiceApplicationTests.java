package com.tcs.intern.accountservice;

import com.tcs.intern.accountservice.client.IClientServiceClient;
import com.tcs.intern.accountservice.messaging.listener.ClientEventListener;
import com.tcs.intern.accountservice.messaging.publisher.AccountEventPublisher;
import com.tcs.intern.accountservice.messaging.publisher.TransactionEventPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/**
 * Smoke test de arranque del contexto de Spring.
 * Usa H2 en-memoria, deshabilita RabbitMQ y mockea los beans de mensajería y Feign.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "app.rabbitmq.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration",
        "app.client-service.url=http://localhost:8081/api/v1",
        "spring.cloud.compatibility-verifier.enabled=false"
})
class AccountServiceApplicationTests {

    @MockBean
    private AccountEventPublisher accountEventPublisher;

    @MockBean
    private TransactionEventPublisher transactionEventPublisher;

    @MockBean
    private ClientEventListener clientEventListener;

    @MockBean
    private IClientServiceClient clientServiceClient;

    @Test
    void contextLoads() {
        // Verifica que el contexto de Spring arranca correctamente
    }
}
