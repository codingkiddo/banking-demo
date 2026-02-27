package com.example.banking.web;

import com.example.banking.domain.Account;
import com.example.banking.service.BankingService;
import com.example.banking.web.dto.AccountResponse;
import com.example.banking.web.dto.CreateAccountRequest;
import com.example.banking.web.dto.MoneyRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
@Validated
public class AccountController {

  private final BankingService banking;

  public AccountController(BankingService banking) {
    this.banking = banking;
  }

  @PostMapping
  public AccountResponse create(@Valid @RequestBody CreateAccountRequest req) {
    Account a = banking.createAccount(req.ownerName(), req.currency());
    return toResponse(a);
  }

  @GetMapping("/{id}")
  public AccountResponse get(@PathVariable @NotBlank String id) {
    return toResponse(banking.getAccountOrThrow(id));
  }

  @PostMapping("/{id}/deposit")
  public AccountResponse deposit(@PathVariable String id, @Valid @RequestBody MoneyRequest req) {
    return toResponse(banking.deposit(id, req.amount()));
  }

  @PostMapping("/{id}/withdraw")
  public AccountResponse withdraw(@PathVariable String id, @Valid @RequestBody MoneyRequest req) {
    return toResponse(banking.withdraw(id, req.amount()));
  }

  private static AccountResponse toResponse(Account a) {
    return new AccountResponse(
        a.getId(),
        a.getOwnerName(),
        a.getCurrency(),
        a.getBalance(),
        a.getVersion(),
        a.getCreatedAt()
    );
  }
}
