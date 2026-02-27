package com.example.banking.web;

import com.example.banking.domain.Transfer;
import com.example.banking.service.BankingService;
import com.example.banking.web.dto.TransferRequest;
import com.example.banking.web.dto.TransferResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
@Validated
public class TransferController {

  private final BankingService banking;

  public TransferController(BankingService banking) {
    this.banking = banking;
  }

  /**
   * Idempotent transfer. Provide:
   *  - Header: Idempotency-Key: <uuid or unique string>
   *  - Body: fromAccountId, toAccountId, amount
   */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public TransferResponse create(@RequestHeader("Idempotency-Key") @NotBlank String idempotencyKey,
                                 @Valid @RequestBody TransferRequest req) {
    Transfer t = banking.transfer(idempotencyKey, req.fromAccountId(), req.toAccountId(), req.amount());
    return toResponse(t);
  }

  @GetMapping("/{id}")
  public TransferResponse get(@PathVariable @NotBlank String id) {
    return toResponse(banking.getTransferOrThrow(id));
  }

  private static TransferResponse toResponse(Transfer t) {
    return new TransferResponse(
        t.getId(),
        t.getIdempotencyKey(),
        t.getFromAccountId(),
        t.getToAccountId(),
        t.getAmount(),
        t.getStatus(),
        t.getCreatedAt()
    );
  }
}
