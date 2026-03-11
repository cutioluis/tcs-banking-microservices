package com.tcs.intern.accountservice.service.contract;

import com.tcs.intern.accountservice.dto.AccountDTO;
import com.tcs.intern.accountservice.dto.CreateAccountDTO;
import com.tcs.intern.accountservice.dto.UpdateAccountDTO;
import com.tcs.intern.accountservice.enums.AccountStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/**
 * Contrato de negocio para la gestión de cuentas bancarias.
 *
 * @author TCS Intern
 * @version 1.0
 */
public interface IAccountService {

    AccountDTO createAccount(CreateAccountDTO dto);

    AccountDTO getAccountById(UUID accountId);

    Page<AccountDTO> getAllAccounts(UUID clientId, AccountStatus status, Pageable pageable);

    AccountDTO updateAccount(UUID accountId, UpdateAccountDTO dto);

    void deleteAccount(UUID accountId);
}
