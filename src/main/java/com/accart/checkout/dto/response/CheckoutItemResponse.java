package com.accart.checkout.dto.response;

import java.math.BigDecimal;

public record CheckoutItemResponse(Long id, String productId, String productName, BigDecimal unitPrice,
                                   int quantity, BigDecimal lineTotal) {
}
