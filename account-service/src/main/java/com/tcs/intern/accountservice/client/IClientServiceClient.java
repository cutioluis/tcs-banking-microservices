package com.tcs.intern.accountservice.client;

import com.tcs.intern.accountservice.dto.ClientDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

/**
 * Cliente Feign para comunicación sincrónica con el client-service.
 *
 * <p>El circuit breaker se activa automáticamente via {@code feign.circuitbreaker.enabled=true}
 * (Resilience4j). El comportamiento de fallback está definido en
 * {@link ClientServiceFallbackFactory}.</p>
 *
 * @author TCS Intern
 * @version 1.0
 */
@FeignClient(
        name = "client-service",
        url = "${app.client-service.url}",
        configuration = ClientServiceFeignConfig.class,
        fallbackFactory = ClientServiceFallbackFactory.class
)
public interface IClientServiceClient {

    /**
     * Obtiene un cliente por ID desde el client-service.
     *
     * @param clientId UUID del cliente
     * @return ClientDTO si existe
     */
    @GetMapping("/clients/{clientId}")
    ClientDTO getClient(@PathVariable UUID clientId);
}
