package com.tcs.intern.accountservice.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Configuración JPA: habilita repositorios y gestión declarativa de transacciones.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Configuration
@EnableJpaRepositories(basePackages = "com.tcs.intern.accountservice.repository")
@EnableTransactionManagement
public class JpaConfig {
}
