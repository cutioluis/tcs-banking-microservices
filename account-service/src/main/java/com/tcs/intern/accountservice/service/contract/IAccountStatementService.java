package com.tcs.intern.accountservice.service.contract;

import com.tcs.intern.accountservice.dto.AccountStatementDTO;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Contrato para la generación de reportes de estado de cuenta.
 *
 * @author TCS Intern
 * @version 1.0
 */
public interface IAccountStatementService {

    AccountStatementDTO generateStatement(UUID clientId, LocalDate startDate, LocalDate endDate);
}
