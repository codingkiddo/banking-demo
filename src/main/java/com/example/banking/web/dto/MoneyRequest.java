package com.example.banking.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record MoneyRequest(
    @NotNull @DecimalMin(value = "0.0001", inclusive = true, message = "amount must be > 0") BigDecimal amount
) {}
