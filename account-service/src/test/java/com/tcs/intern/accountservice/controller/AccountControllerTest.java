package com.tcs.intern.accountservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcs.intern.accountservice.dto.AccountDTO;
import com.tcs.intern.accountservice.dto.CreateAccountDTO;
import com.tcs.intern.accountservice.enums.AccountStatus;
import com.tcs.intern.accountservice.enums.AccountType;
import com.tcs.intern.accountservice.exception.AccountNotFoundException;
import com.tcs.intern.accountservice.exception.GlobalExceptionHandler;
import com.tcs.intern.accountservice.service.contract.IAccountService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests de controlador para AccountController usando MockMvc.
 *
 * @author TCS Intern
 * @version 1.0
 */
@WebMvcTest(controllers = AccountController.class,
        excludeAutoConfiguration = SecurityAutoConfiguration.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("AccountController Tests")
class AccountControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean  private IAccountService accountService;

    @Test
    @DisplayName("POST /v1/accounts - debe retornar 201 con la cuenta creada")
    void createAccount_shouldReturn201() throws Exception {
        UUID clientId = UUID.randomUUID();
        CreateAccountDTO dto = CreateAccountDTO.builder()
                .clientId(clientId)
                .accountType(AccountType.SAVINGS)
                .initialBalance(new BigDecimal("1000.00"))
                .status(AccountStatus.ACTIVE)
                .build();

        AccountDTO response = AccountDTO.builder()
                .accountId(UUID.randomUUID())
                .clientId(clientId)
                .accountNumber("123456789012345678")
                .accountType(AccountType.SAVINGS)
                .currentBalance(new BigDecimal("1000.00"))
                .status(AccountStatus.ACTIVE)
                .build();

        when(accountService.createAccount(any())).thenReturn(response);

        mockMvc.perform(post("/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountType").value("SAVINGS"))
                .andExpect(jsonPath("$.currentBalance").value(1000.00));
    }

    @Test
    @DisplayName("POST /v1/accounts - sin clientId debe retornar 400")
    void createAccount_missingClientId_shouldReturn400() throws Exception {
        CreateAccountDTO invalid = CreateAccountDTO.builder()
                .accountType(AccountType.SAVINGS)
                .initialBalance(new BigDecimal("1000.00"))
                .status(AccountStatus.ACTIVE)
                .build();

        mockMvc.perform(post("/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /v1/accounts - debe retornar 200 con lista paginada")
    void getAllAccounts_shouldReturn200() throws Exception {
        when(accountService.getAllAccounts(any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/v1/accounts"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /v1/accounts/{id} - cuenta no encontrada debe retornar 404")
    void getAccountById_notFound_shouldReturn404() throws Exception {
        UUID id = UUID.randomUUID();
        when(accountService.getAccountById(id))
                .thenThrow(new AccountNotFoundException("Account not found: " + id));

        mockMvc.perform(get("/v1/accounts/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("DELETE /v1/accounts/{id} - debe retornar 204")
    void deleteAccount_shouldReturn204() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(accountService).deleteAccount(id);

        mockMvc.perform(delete("/v1/accounts/{id}", id))
                .andExpect(status().isNoContent());
    }
}
