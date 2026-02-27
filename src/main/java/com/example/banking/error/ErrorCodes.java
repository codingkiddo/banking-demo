package com.example.banking.error;

public final class ErrorCodes {
  private ErrorCodes() {}

  public static final String ACCOUNT_NOT_FOUND = "account.not_found";
  public static final String ACCOUNT_CURRENCY_MISMATCH = "account.currency_mismatch";
  public static final String ACCOUNT_INSUFFICIENT_FUNDS = "account.insufficient_funds";
  public static final String AMOUNT_INVALID = "amount.invalid";
  public static final String TRANSFER_SAME_ACCOUNT = "transfer.same_account";
  public static final String TRANSFER_IDEMPOTENCY_CONFLICT = "transfer.idempotency_conflict";
  public static final String TRANSFER_NOT_FOUND = "transfer.not_found";
}
