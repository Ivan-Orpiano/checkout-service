package com.accart.checkout.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CheckoutItemRequest(
        @NotBlank @Size(max = 64) String productId,
        @NotNull @Positive @Max(1000) Integer quantity) {
}
