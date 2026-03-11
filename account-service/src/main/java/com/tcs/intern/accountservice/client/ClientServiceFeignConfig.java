package com.tcs.intern.accountservice.client;

import com.tcs.intern.accountservice.exception.ClientNotFoundException;
import feign.Response;
import feign.codec.ErrorDecoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración personalizada del cliente Feign para client-service.
 * Mapea las respuestas de error HTTP a excepciones de negocio.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Configuration
@Slf4j
public class ClientServiceFeignConfig {

    @Bean
    public ErrorDecoder errorDecoder() {
        return new ClientServiceErrorDecoder();
    }

    static class ClientServiceErrorDecoder implements ErrorDecoder {

        @Override
        public Exception decode(String methodKey, Response response) {
            log.warn("Feign error from {}: HTTP {}", methodKey, response.status());

            return switch (response.status()) {
                case 404 -> new ClientNotFoundException(
                        "Client not found in client-service");
                default -> new RuntimeException(
                        "Unexpected error from client-service: HTTP " + response.status());
            };
        }
    }
}
