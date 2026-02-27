package com.example.banking.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountResponse(
    String id,
    String ownerName,
    String currency,
    BigDecimal balance,
    long version,
    Instant createdAt
) {}
