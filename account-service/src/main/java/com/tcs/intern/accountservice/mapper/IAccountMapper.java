package com.tcs.intern.accountservice.mapper;

import com.tcs.intern.accountservice.dto.AccountDTO;
import com.tcs.intern.accountservice.dto.CreateAccountDTO;
import com.tcs.intern.accountservice.entity.Account;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

/**
 * Mapper MapStruct para conversión entre {@link Account} y sus DTOs.
 *
 * @author TCS Intern
 * @version 1.0
 */
@Mapper(componentModel = "spring")
public interface IAccountMapper {

    AccountDTO toDTO(Account account);

    List<AccountDTO> toDTOList(List<Account> accounts);

    @Mapping(target = "accountId", ignore = true)
    @Mapping(target = "accountNumber", ignore = true)
    @Mapping(target = "currentBalance", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "transactions", ignore = true)
    Account toEntity(CreateAccountDTO dto);
}
