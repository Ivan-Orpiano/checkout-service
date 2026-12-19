package com.accart.checkout.service;

import com.accart.checkout.config.CheckoutProperties;
import com.accart.checkout.config.CheckoutProperties.Product;
import com.accart.checkout.dto.request.CheckoutItemRequest;
import com.accart.checkout.dto.request.CreateCheckoutRequest;
import com.accart.checkout.dto.request.ShippingAddressRequest;
import com.accart.checkout.entity.Checkout;
import com.accart.checkout.entity.CheckoutStatus;
import com.accart.checkout.exception.CheckoutException;
import com.accart.checkout.mapper.CheckoutMapper;
import com.accart.checkout.repository.CheckoutRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class DefaultCheckoutServiceTest {
    private final UUID owner = UUID.randomUUID();
    private final CheckoutRepository checkouts = mock(CheckoutRepository.class);
    private final CheckoutMapper mapper = new CheckoutMapper();
    private final CheckoutProperties pricing = new CheckoutProperties("PHP", new BigDecimal("2.50"), List.of(
            new Product("A", "Apple", new BigDecimal("0.10")),
            new Product("B", "Banana", new BigDecimal("1.99"))));
    private final CheckoutService service = new DefaultCheckoutService(checkouts, mapper, pricing);
    private final ShippingAddressRequest address = new ShippingAddressRequest("Ana", "+639171234567", "1 Main",
            null, "Manila", "Metro Manila", "1000", "PH");

    @Test
    void snapshotsCatalogPricesAndAddsShippingOnceAcrossMultipleLines() {
        when(checkouts.saveAndFlush(any(Checkout.class))).thenAnswer(returnsFirstArg());
        var request = new CreateCheckoutRequest("PHP", "COD", address,
                List.of(new CheckoutItemRequest("A", 3), new CheckoutItemRequest("B", 2)));

        var result = service.create(owner, request);

        assertThat(result.userId()).isEqualTo(owner);
        assertThat(result.status()).isEqualTo(CheckoutStatus.PENDING);
        assertThat(result.items()).hasSize(2);
        assertThat(result.items().getFirst().productName()).isEqualTo("Apple");
        assertThat(result.items().getFirst().unitPrice()).isEqualByComparingTo("0.10");
        assertThat(result.items().getFirst().lineTotal()).isEqualByComparingTo("0.30");
        assertThat(result.items().getLast().lineTotal()).isEqualByComparingTo("3.98");
        assertThat(result.subtotal()).isEqualByComparingTo("4.28");
        assertThat(result.shippingFee()).isEqualByComparingTo("2.50");
        assertThat(result.total()).isEqualByComparingTo("6.78");
        verify(checkouts).saveAndFlush(any(Checkout.class));
    }

    @Test
    void unknownProductAfterAValidItemDoesNotPersistAPartialCheckout() {
        var request = new CreateCheckoutRequest("PHP", "COD", address,
                List.of(new CheckoutItemRequest("A", 1), new CheckoutItemRequest("missing", 1)));
        assertThatThrownBy(() -> service.create(owner, request))
                .isInstanceOfSatisfying(CheckoutException.class, ex -> assertThat(ex.code()).isEqualTo("UNKNOWN_PRODUCT"));
        verifyNoInteractions(checkouts);
    }

    @Test
    void rejectsCurrencyThatWouldRelabelTheCatalogPrices() {
        var request = new CreateCheckoutRequest("USD", "COD", address, List.of(new CheckoutItemRequest("A", 1)));
        assertThatThrownBy(() -> service.create(owner, request))
                .isInstanceOfSatisfying(CheckoutException.class,
                        ex -> assertThat(ex.code()).isEqualTo("UNSUPPORTED_CURRENCY"));
        verifyNoInteractions(checkouts);
    }

    @Test
    void cancelsOnlyOnceAndKeepsTheOriginalAmounts() {
        var id = UUID.randomUUID();
        var checkout = new Checkout(owner, "PHP", "COD", mapper.toAddress(address), pricing.shippingFee());
        checkout.addItem("B", "Banana", new BigDecimal("1.99"), 1);
        when(checkouts.findForUpdateByIdAndUserId(id, owner)).thenReturn(Optional.of(checkout));

        var cancelled = service.cancel(owner, id);

        assertThat(cancelled.status()).isEqualTo(CheckoutStatus.CANCELLED);
        assertThat(cancelled.total()).isEqualByComparingTo("4.49");
        assertThatThrownBy(() -> service.cancel(owner, id))
                .isInstanceOfSatisfying(CheckoutException.class, ex -> assertThat(ex.status()).isEqualTo(HttpStatus.CONFLICT));
        verify(checkouts).flush();
    }

    @Test
    void readAndCancelNeverFallBackToAnUnscopedLookup() {
        var id = UUID.randomUUID();
        assertThatThrownBy(() -> service.get(owner, id))
                .isInstanceOfSatisfying(CheckoutException.class, ex -> assertThat(ex.status()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.cancel(owner, id))
                .isInstanceOfSatisfying(CheckoutException.class, ex -> assertThat(ex.status()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(checkouts).findByIdAndUserId(id, owner);
        verify(checkouts).findForUpdateByIdAndUserId(id, owner);
        verifyNoMoreInteractions(checkouts);
    }
}
