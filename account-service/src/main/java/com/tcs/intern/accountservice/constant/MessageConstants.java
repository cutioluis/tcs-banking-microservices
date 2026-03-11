package com.tcs.intern.accountservice.constant;

/**
 * Constantes de mensajes de error y log del account-service.
 *
 * @author TCS Intern
 * @version 1.0
 */
public final class MessageConstants {

    private MessageConstants() {}

    // Account 
    public static final String ACCOUNT_NOT_FOUND = "Account not found: %s";
    public static final String ACCOUNT_NOT_ACTIVE = "Account is not active. Current status: %s";
    public static final String DUPLICATE_ACCOUNT = "Client already has a %s account";
    public static final String ACCOUNT_CREATED = "Account created successfully: {}";
    public static final String ACCOUNT_UPDATED = "Account updated successfully: {}";
    public static final String ACCOUNT_DELETED = "Account deactivated successfully: {}";

    // Transaction 
    public static final String TRANSACTION_NOT_FOUND = "Transaction not found: %s";
    public static final String INSUFFICIENT_BALANCE =
            "Insufficient balance. Available: $%.2f, Requested: $%.2f";
    public static final String INVALID_TRANSACTION_AMOUNT = "Transaction amount must be positive";
    public static final String TRANSACTION_NOT_PENDING =
            "Transaction cannot be modified. Current status: %s";
    public static final String TRANSACTION_CREATED = "Transaction created: {}";
    public static final String TRANSACTION_REVERSED = "Transaction reversed: {}";

    // Client
    public static final String CLIENT_NOT_FOUND = "Client not found: %s";
    public static final String CLIENT_SERVICE_UNAVAILABLE =
            "Client service is temporarily unavailable";
}
