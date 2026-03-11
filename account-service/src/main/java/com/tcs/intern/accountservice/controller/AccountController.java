package com.tcs.intern.accountservice.controller;

import com.tcs.intern.accountservice.dto.AccountDTO;
import com.tcs.intern.accountservice.dto.CreateAccountDTO;
import com.tcs.intern.accountservice.dto.UpdateAccountDTO;
import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.service.contract.IAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controlador REST para la gestión de cuentas bancarias.
 * Base path: {@code /api/v1/accounts}
 *
 * @author TCS Intern
 * @version 1.0
 */
@RestController
@RequestMapping("/v1/accounts")
@RequiredArgsConstructor
@Slf4j
public class AccountController {

    private final IAccountService accountService;

    /**
     * POST /v1/accounts — Crear nueva cuenta.
     */
    @PostMapping
    public ResponseEntity<AccountDTO> createAccount(@Valid @RequestBody CreateAccountDTO dto) {
        log.debug("POST /v1/accounts - clientId: {}", dto.getClientId());
        AccountDTO created = accountService.createAccount(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * GET /v1/accounts — Listar todas las cuentas con filtros opcionales.
     */
    @GetMapping
    public ResponseEntity<Page<AccountDTO>> getAllAccounts(
            @RequestParam(required = false) UUID clientId,
            @RequestParam(required = false) AccountStatus status,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {

        log.debug("GET /v1/accounts - clientId: {}, status: {}", clientId, status);
        return ResponseEntity.ok(accountService.getAllAccounts(clientId, status, pageable));
    }

    /**
     * GET /v1/accounts/{accountId} — Obtener cuenta por ID.
     */
    @GetMapping("/{accountId}")
    public ResponseEntity<AccountDTO> getAccountById(@PathVariable UUID accountId) {
        log.debug("GET /v1/accounts/{}", accountId);
        return ResponseEntity.ok(accountService.getAccountById(accountId));
    }

    /**
     * PUT /v1/accounts/{accountId} — Actualizar estado de la cuenta.
     */
    @PutMapping("/{accountId}")
    public ResponseEntity<AccountDTO> updateAccount(
            @PathVariable UUID accountId,
            @Valid @RequestBody UpdateAccountDTO dto) {

        log.debug("PUT /v1/accounts/{} - status: {}", accountId, dto.getStatus());
        return ResponseEntity.ok(accountService.updateAccount(accountId, dto));
    }

    /**
     * DELETE /v1/accounts/{accountId} — Desactivar cuenta (soft delete).
     */
    @DeleteMapping("/{accountId}")
    public ResponseEntity<Void> deleteAccount(@PathVariable UUID accountId) {
        log.debug("DELETE /v1/accounts/{}", accountId);
        accountService.deleteAccount(accountId);
        return ResponseEntity.noContent().build();
    }
}
