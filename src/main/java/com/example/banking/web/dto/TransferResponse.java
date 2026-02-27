package com.example.banking.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TransferResponse(
    String id,
    String idempotencyKey,
    String fromAccountId,
    String toAccountId,
    BigDecimal amount,
    String status,
    Instant createdAt
) {}
