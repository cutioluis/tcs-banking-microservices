package com.tcs.intern.clientservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifica que el contexto de Spring Boot carga correctamente.
 * Se mockean las dependencias de infraestructura (RabbitMQ) para no
 * requerir servicios externos durante la ejecución del test.
 */
@SpringBootTest
@ActiveProfiles("test")
class ClientServiceApplicationTests {

	@MockBean
	RabbitTemplate rabbitTemplate;

	@MockBean
	ConnectionFactory connectionFactory;

	@Test
	void contextLoads() {
	}
}
