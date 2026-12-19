package com.accart.checkout.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateCheckoutRequest(
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotBlank @Size(max = 40) String paymentMethod,
        @NotNull @Valid ShippingAddressRequest shippingAddress,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid CheckoutItemRequest> items) {
}
