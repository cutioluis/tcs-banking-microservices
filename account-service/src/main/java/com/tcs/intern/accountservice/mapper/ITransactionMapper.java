package com.tcs.intern.accountservice.mapper;

import com.tcs.intern.accountservice.dto.CreateTransactionDTO;
import com.tcs.intern.accountservice.dto.TransactionDTO;
import com.tcs.intern.accountservice.entity.Transaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

/**
 * Mapper MapStruct para conversión entre {@link Transaction} y sus DTOs.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Mapper(componentModel = "spring")
public interface ITransactionMapper {

    @Mapping(target = "accountId", source = "account.accountId")
    TransactionDTO toDTO(Transaction transaction);

    List<TransactionDTO> toDTOList(List<Transaction> transactions);

    @Mapping(target = "transactionId", ignore = true)
    @Mapping(target = "account", ignore = true)
    @Mapping(target = "transactionDate", ignore = true)
    @Mapping(target = "balanceAfter", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    Transaction toEntity(CreateTransactionDTO dto);
}
