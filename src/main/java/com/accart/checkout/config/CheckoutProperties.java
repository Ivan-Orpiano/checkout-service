package com.accart.checkout.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.List;

@Validated
@ConfigurationProperties("accart.checkout")
public record CheckoutProperties(
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal shippingFee,
        @NotEmpty List<@Valid @NotNull Product> products) {

    public record Product(
            @NotBlank @Size(max = 64) String id,
            @NotBlank @Size(max = 160) String name,
            @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal unitPrice) {
    }
}
