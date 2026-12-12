package com.moviebooking.entity;

import com.moviebooking.entity.enums.WalletTxType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "wallet_transactions", indexes = {
        @Index(name = "idx_wallet_user_dt", columnList = "user_id, createdAt")
})
public class WalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WalletTxType type;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal balanceAfter;

    @Column(nullable = false, length = 200)
    private String description;

    @Column(nullable = false, length = 64)
    private String referenceCode;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public WalletTransaction() {}

    public WalletTransaction(User user, WalletTxType type, BigDecimal amount,
                             BigDecimal balanceAfter, String description, String referenceCode) {
        this.user = user;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.description = description;
        this.referenceCode = referenceCode;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public WalletTxType getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public String getDescription() { return description; }
    public String getReferenceCode() { return referenceCode; }
    public Instant getCreatedAt() { return createdAt; }
}

