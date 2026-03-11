package com.tcs.intern.accountservice.controller;

import com.tcs.intern.accountservice.dto.CreateTransactionDTO;
import com.tcs.intern.accountservice.dto.TransactionDTO;
import com.tcs.intern.accountservice.dto.UpdateTransactionDTO;
import com.tcs.intern.accountservice.enums.TransactionType;
import com.tcs.intern.accountservice.service.contract.ITransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Controlador REST para la gestión de transacciones/movimientos bancarios.
 * Base path: {@code /api/v1/transactions} y {@code /api/v1/accounts/{id}/transactions}
 *
 * @author TCS Intern
 * @version 1.0
 */
@RestController
@RequiredArgsConstructor
@Slf4j
public class TransactionController {

    private final ITransactionService transactionService;

    /**
     * POST /v1/transactions — Registrar nueva transacción.
     */
    @PostMapping("/v1/transactions")
    public ResponseEntity<TransactionDTO> createTransaction(
            @Valid @RequestBody CreateTransactionDTO dto) {

        log.debug("POST /v1/transactions - accountId: {}, type: {}", dto.getAccountId(), dto.getTransactionType());
        TransactionDTO created = transactionService.createTransaction(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * GET /v1/transactions — Listar transacciones con filtros opcionales.
     */
    @GetMapping("/v1/transactions")
    public ResponseEntity<Page<TransactionDTO>> getAllTransactions(
            @RequestParam(required = false) UUID accountId,
            @RequestParam(required = false) TransactionType type,
            @PageableDefault(size = 10, sort = "transactionDate") Pageable pageable) {

        log.debug("GET /v1/transactions - accountId: {}, type: {}", accountId, type);
        return ResponseEntity.ok(transactionService.getAllTransactions(accountId, type, pageable));
    }

    /**
     * GET /v1/transactions/{transactionId} — Obtener transacción por ID.
     */
    @GetMapping("/v1/transactions/{transactionId}")
    public ResponseEntity<TransactionDTO> getTransactionById(@PathVariable UUID transactionId) {
        log.debug("GET /v1/transactions/{}", transactionId);
        return ResponseEntity.ok(transactionService.getTransactionById(transactionId));
    }

    /**
     * GET /v1/accounts/{accountId}/transactions — Transacciones de una cuenta con rango de fechas.
     */
    @GetMapping("/v1/accounts/{accountId}/transactions")
    public ResponseEntity<List<TransactionDTO>> getAccountTransactions(
            @PathVariable UUID accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        log.debug("GET /v1/accounts/{}/transactions - from {} to {}", accountId, startDate, endDate);
        return ResponseEntity.ok(transactionService.getAccountTransactions(accountId, startDate, endDate));
    }

    /**
     * PUT /v1/transactions/{transactionId} — Actualizar transacción (solo PENDING).
     */
    @PutMapping("/v1/transactions/{transactionId}")
    public ResponseEntity<TransactionDTO> updateTransaction(
            @PathVariable UUID transactionId,
            @Valid @RequestBody UpdateTransactionDTO dto) {

        log.debug("PUT /v1/transactions/{}", transactionId);
        return ResponseEntity.ok(transactionService.updateTransaction(transactionId, dto));
    }

    /**
     * DELETE /v1/transactions/{transactionId} — Cancelar o revertir transacción.
     */
    @DeleteMapping("/v1/transactions/{transactionId}")
    public ResponseEntity<Void> deleteTransaction(@PathVariable UUID transactionId) {
        log.debug("DELETE /v1/transactions/{}", transactionId);
        transactionService.deleteTransaction(transactionId);
        return ResponseEntity.noContent().build();
    }
}
