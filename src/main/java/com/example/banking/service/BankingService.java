package com.example.banking.service;

import com.example.banking.domain.Account;
import com.example.banking.domain.Transfer;
import com.example.banking.error.ApiException;
import com.example.banking.error.ErrorCodes;
import com.example.banking.repo.AccountRepository;
import com.example.banking.repo.TransferRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class BankingService {

  private final AccountRepository accountRepo;
  private final TransferRepository transferRepo;

  public BankingService(AccountRepository accountRepo, TransferRepository transferRepo) {
    this.accountRepo = accountRepo;
    this.transferRepo = transferRepo;
  }

  public Account createAccount(String ownerName, String currency) {
    // Basic sanity (DTO validation covers most)
    return accountRepo.save(new Account(ownerName, currency.toUpperCase()));
  }

  public Account getAccountOrThrow(String id) {
    return accountRepo.findById(id)
        .orElseThrow(() -> ApiException.notFound(ErrorCodes.ACCOUNT_NOT_FOUND, id));
  }

  @Transactional
  public Account deposit(String accountId, BigDecimal amount) {
    validateAmount(amount);
    Account a = getAccountOrThrow(accountId);
    a.deposit(amount);
    return a;
  }

  @Transactional
  public Account withdraw(String accountId, BigDecimal amount) {
    validateAmount(amount);
    Account a = getAccountOrThrow(accountId);
    if (a.getBalance().compareTo(amount) < 0) {
      throw ApiException.badRequest(ErrorCodes.ACCOUNT_INSUFFICIENT_FUNDS, a.getId(), a.getBalance(), amount);
    }
    a.withdraw(amount);
    return a;
  }

  /**
   * Idempotent transfer:
   * - Requires Idempotency-Key.
   * - If same key repeats with SAME request -> return existing transfer.
   * - If same key repeats with DIFFERENT request -> 409 conflict.
   */
  @Transactional
  public Transfer transfer(String idempotencyKey, String fromId, String toId, BigDecimal amount) {
    validateAmount(amount);

    if (fromId.equals(toId)) {
      throw ApiException.badRequest(ErrorCodes.TRANSFER_SAME_ACCOUNT, fromId);
    }

    String requestHash = sha256(fromId + "|" + toId + "|" + amount.toPlainString());

    var existing = transferRepo.findByIdempotencyKey(idempotencyKey);
    if (existing.isPresent()) {
      Transfer t = existing.get();
      if (!t.getRequestHash().equals(requestHash)) {
        throw ApiException.conflict(ErrorCodes.TRANSFER_IDEMPOTENCY_CONFLICT, idempotencyKey);
      }
      return t;
    }

    Account from = getAccountOrThrow(fromId);
    Account to = getAccountOrThrow(toId);

    if (!from.getCurrency().equalsIgnoreCase(to.getCurrency())) {
      throw ApiException.badRequest(
          ErrorCodes.ACCOUNT_CURRENCY_MISMATCH,
          from.getId(), to.getId(), from.getCurrency(), to.getCurrency()
      );
    }

    if (from.getBalance().compareTo(amount) < 0) {
      throw ApiException.badRequest(ErrorCodes.ACCOUNT_INSUFFICIENT_FUNDS, from.getId(), from.getBalance(), amount);
    }

    // Debit + credit
    from.withdraw(amount);
    to.deposit(amount);

    Transfer created = new Transfer(idempotencyKey, requestHash, fromId, toId, amount, "COMPLETED");
    return transferRepo.save(created);
  }

  public Transfer getTransferOrThrow(String id) {
    return transferRepo.findById(id)
        .orElseThrow(() -> ApiException.notFound(ErrorCodes.TRANSFER_NOT_FOUND, id));
  }

  private void validateAmount(BigDecimal amount) {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      throw ApiException.badRequest(ErrorCodes.AMOUNT_INVALID, amount);
    }
  }

  private String sha256(String s) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] hash = md.digest(s.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hash);
    } catch (Exception e) {
      throw new IllegalStateException("hash failed", e);
    }
  }
}
