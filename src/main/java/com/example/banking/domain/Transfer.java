package com.example.banking.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transfers",
  uniqueConstraints = {
    @UniqueConstraint(name = "uk_transfers_idempotency_key", columnNames = "idempotencyKey")
  }
)
public class Transfer {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private String id;

  @Column(nullable = false)
  private String idempotencyKey;

  @Column(nullable = false)
  private String requestHash; // to detect same key used with different payload

  @Column(nullable = false)
  private String fromAccountId;

  @Column(nullable = false)
  private String toAccountId;

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal amount;

  @Column(nullable = false, length = 12)
  private String status; // COMPLETED for demo

  @Column(nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  protected Transfer() {}

  public Transfer(String idempotencyKey, String requestHash, String fromAccountId, String toAccountId,
                  BigDecimal amount, String status) {
    this.idempotencyKey = idempotencyKey;
    this.requestHash = requestHash;
    this.fromAccountId = fromAccountId;
    this.toAccountId = toAccountId;
    this.amount = amount;
    this.status = status;
  }

  public String getId() { return id; }
  public String getIdempotencyKey() { return idempotencyKey; }
  public String getRequestHash() { return requestHash; }
  public String getFromAccountId() { return fromAccountId; }
  public String getToAccountId() { return toAccountId; }
  public BigDecimal getAmount() { return amount; }
  public String getStatus() { return status; }
  public Instant getCreatedAt() { return createdAt; }
}
