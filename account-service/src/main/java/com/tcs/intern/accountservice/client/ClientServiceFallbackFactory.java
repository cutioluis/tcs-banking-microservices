package com.tcs.intern.accountservice.client;

import com.tcs.intern.accountservice.constant.MessageConstants;
import com.tcs.intern.accountservice.dto.ClientDTO;
import com.tcs.intern.accountservice.exception.ClientNotFoundException;
import com.tcs.intern.accountservice.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Fallback factory para el cliente Feign del client-service.
 *
 * <p>Si el circuit breaker está abierto o la llamada falla,
 * este factory decide qué excepción lanzar según la causa.</p>
 *
 * @author TCS Intern
 * @version 1.0
 */
@Component
@Slf4j
public class ClientServiceFallbackFactory implements FallbackFactory<IClientServiceClient> {

    @Override
    public IClientServiceClient create(Throwable cause) {
        return new IClientServiceClient() {
            @Override
            public ClientDTO getClient(UUID clientId) {
                log.warn("Fallback activated for getClient({}): {}", clientId, cause.getMessage());

                if (cause instanceof ClientNotFoundException) {
                    throw (ClientNotFoundException) cause;
                }
                throw new ServiceUnavailableException(MessageConstants.CLIENT_SERVICE_UNAVAILABLE);
            }
        };
    }
}
