package com.tcs.intern.accountservice.controller;

import com.tcs.intern.accountservice.dto.AccountStatementDTO;
import com.tcs.intern.accountservice.service.contract.IAccountStatementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Controlador REST para la generación de reportes de estado de cuenta (RF-004).
 * Base path: {@code /api/v1/reports}
 *
 * @author TCS Intern
 * @version 1.0
 */
@RestController
@RequestMapping("/v1/reports")
@RequiredArgsConstructor
@Slf4j
public class AccountStatementController {

    private final IAccountStatementService accountStatementService;

    /**
     * GET /v1/reports/account-statement — Generar estado de cuenta por cliente y rango de fechas.
     *
     * @param clientId  ID del cliente (requerido)
     * @param startDate Fecha inicio (YYYY-MM-DD, requerido)
     * @param endDate   Fecha fin (YYYY-MM-DD, requerido)
     */
    @GetMapping("/account-statement")
    public ResponseEntity<AccountStatementDTO> getAccountStatement(
            @RequestParam UUID clientId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        log.debug("GET /v1/reports/account-statement - clientId: {}, from {} to {}", clientId, startDate, endDate);
        AccountStatementDTO statement = accountStatementService.generateStatement(clientId, startDate, endDate);
        return ResponseEntity.ok(statement);
    }
}
