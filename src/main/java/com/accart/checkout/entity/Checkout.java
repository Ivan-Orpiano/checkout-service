package com.accart.checkout.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "checkouts", indexes = {
        @Index(name = "idx_checkouts_user_created", columnList = "user_id, created_at, id"),
        @Index(name = "idx_checkouts_status", columnList = "status")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Checkout {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_id", length = 36, nullable = false, updatable = false, columnDefinition = "CHAR(36)")
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 16)
    private CheckoutStatus status = CheckoutStatus.PENDING;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "subtotal", nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO.setScale(2);

    @Column(name = "shipping_fee", nullable = false, precision = 19, scale = 2)
    private BigDecimal shippingFee;

    @Column(name = "total", nullable = false, precision = 19, scale = 2)
    private BigDecimal total;

    @Column(name = "payment_method", nullable = false, length = 40)
    private String paymentMethod;

    @Embedded
    private ShippingAddress shippingAddress;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Batch the collections after paging parents so the database can apply the page limit.
    @OneToMany(mappedBy = "checkout", cascade = CascadeType.PERSIST)
    @OrderBy("id ASC")
    @BatchSize(size = 100)
    private List<CheckoutItem> items = new ArrayList<>();

    public Checkout(UUID userId, String currency, String paymentMethod, ShippingAddress shippingAddress,
                    BigDecimal shippingFee) {
        this.userId = userId;
        this.currency = currency;
        this.paymentMethod = paymentMethod;
        this.shippingAddress = shippingAddress;
        this.shippingFee = shippingFee.setScale(2);
        this.total = this.shippingFee;
    }

    public List<CheckoutItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void addItem(String productId, String productName, BigDecimal unitPrice, int quantity) {
        var item = new CheckoutItem(this, productId, productName, unitPrice, quantity);
        items.add(item);
        subtotal = subtotal.add(item.getLineTotal());
        total = subtotal.add(shippingFee);
    }

    public boolean cancel() {
        if (status != CheckoutStatus.PENDING) {
            return false;
        }
        status = CheckoutStatus.CANCELLED;
        return true;
    }
}
