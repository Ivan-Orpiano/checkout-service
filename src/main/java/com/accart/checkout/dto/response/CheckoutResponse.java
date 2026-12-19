package com.accart.checkout.dto.response;

import com.accart.checkout.entity.CheckoutStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CheckoutResponse(UUID id, UUID userId, CheckoutStatus status, String currency,
                               BigDecimal subtotal, BigDecimal shippingFee, BigDecimal total,
                               String paymentMethod, ShippingAddressResponse shippingAddress,
                               List<CheckoutItemResponse> items, Instant createdAt, Instant updatedAt) {
}
