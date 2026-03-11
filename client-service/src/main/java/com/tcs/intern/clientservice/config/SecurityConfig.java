package com.tcs.intern.clientservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuración de seguridad del microservicio.
 * Deshabilita el login form de Spring Security (out of scope para este reto)
 * y expone el BCryptPasswordEncoder para encriptación de passwords de clientes.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Permite acceso sin autenticación a todos los endpoints REST
     * (la autenticación/autorización está fuera del alcance de este reto).
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }

    /**
     * Encoder BCrypt para encriptación de passwords de clientes.
     *
     * @return instancia de BCryptPasswordEncoder con strength por defecto (10)
     */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
