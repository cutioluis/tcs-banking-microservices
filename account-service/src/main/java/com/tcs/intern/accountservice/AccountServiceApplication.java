package com.tcs.intern.accountservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Punto de entrada del microservicio account-service.
 * Gestiona cuentas bancarias, transacciones y reportes de estado de cuenta.
 *
 * @author TCS Intern
 * @version 1.0
 */
@SpringBootApplication
@EnableFeignClients
public class AccountServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(AccountServiceApplication.class, args);
	}
}
