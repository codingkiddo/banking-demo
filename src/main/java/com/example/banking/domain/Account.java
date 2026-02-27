package com.example.banking.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "accounts")
public class Account {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private String id;

  @Column(nullable = false)
  private String ownerName;

  @Column(nullable = false, length = 3)
  private String currency; // ISO 4217 (simple string for demo)

  @Column(nullable = false, precision = 19, scale = 4)
  private BigDecimal balance = BigDecimal.ZERO;

  @Version
  private long version;

  @Column(nullable = false, updatable = false)
  private Instant createdAt = Instant.now();

  protected Account() {}

  public Account(String ownerName, String currency) {
    this.ownerName = ownerName;
    this.currency = currency;
    this.balance = BigDecimal.ZERO;
  }

  public String getId() { return id; }
  public String getOwnerName() { return ownerName; }
  public String getCurrency() { return currency; }
  public BigDecimal getBalance() { return balance; }
  public long getVersion() { return version; }
  public Instant getCreatedAt() { return createdAt; }

  public void deposit(BigDecimal amount) {
    this.balance = this.balance.add(amount);
  }

  public void withdraw(BigDecimal amount) {
    this.balance = this.balance.subtract(amount);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Account that)) return false;
    return Objects.equals(id, that.id);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(id);
  }
}
