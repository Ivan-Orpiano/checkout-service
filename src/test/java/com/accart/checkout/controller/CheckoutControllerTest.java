package com.accart.checkout.controller;

import com.accart.checkout.dto.response.CheckoutPageResponse;
import com.accart.checkout.exception.CheckoutException;
import com.accart.checkout.security.HeaderCurrentUserProvider;
import com.accart.checkout.security.UnavailableCurrentUserProvider;
import com.accart.checkout.service.CheckoutService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CheckoutController.class)
@Import({HeaderCurrentUserProvider.class, UnavailableCurrentUserProvider.class})
@ActiveProfiles("local")
class CheckoutControllerTest {
    private static final String ROOT = "/api/checkouts";
    private static final UUID USER = UUID.randomUUID();

    @Autowired MockMvc mvc;
    @MockitoBean CheckoutService checkouts;

    @Test
    void invalidAddressAndQuantityReturnFieldErrors() throws Exception {
        String body = """
                {
                  "currency": "PHP", "paymentMethod": "COD",
                  "shippingAddress": {
                    "name": "Ana", "phone": "+639171234567", "line1": "1 Main",
                    "city": " ", "province": "Metro Manila", "postalCode": "1000", "country": "PH"
                  },
                  "items": [{"productId": "SKU-1", "quantity": 0}]
                }
                """;
        mvc.perform(post(ROOT).header("X-User-Id", USER).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.path").value(ROOT))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.details[*].field", hasItems("shippingAddress.city", "items[0].quantity")));
        verifyNoInteractions(checkouts);
    }

    @Test
    void malformedBodyReturnsBadRequest() throws Exception {
        mvc.perform(post(ROOT).header("X-User-Id", USER).contentType(APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
        verifyNoInteractions(checkouts);
    }

    @Test
    void missingMalformedOrAmbiguousIdentityIsRejected() throws Exception {
        mvc.perform(get(ROOT)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
        mvc.perform(get(ROOT).header("X-User-Id", "1-2-3-4-5")).andExpect(status().isUnauthorized());
        mvc.perform(get(ROOT).header("X-User-Id", USER, UUID.randomUUID())).andExpect(status().isUnauthorized());
        verifyNoInteractions(checkouts);
    }

    @Test
    void readAndCancelUseTheCallerAndHideMissingOrForeignCheckouts() throws Exception {
        UUID id = UUID.randomUUID();
        var missing = new CheckoutException(HttpStatus.NOT_FOUND, "CHECKOUT_NOT_FOUND", "Checkout not found");
        when(checkouts.get(USER, id)).thenThrow(missing);
        when(checkouts.cancel(USER, id)).thenThrow(missing);

        mvc.perform(get(ROOT + "/{id}", id).header("X-User-Id", USER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("CHECKOUT_NOT_FOUND"));
        mvc.perform(patch(ROOT + "/{id}/cancel", id).header("X-User-Id", USER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("CHECKOUT_NOT_FOUND"));
    }

    @Test
    void listUsesTheCallerAndDefaultPage() throws Exception {
        when(checkouts.list(USER, 0, 20)).thenReturn(new CheckoutPageResponse(List.of(), 0, 20, 0, 0));
        mvc.perform(get(ROOT).header("X-User-Id", USER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.size").value(20));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/invalid-id", "?page=-1", "?size=0", "?size=101", "?size=abc", "?page=2147483647"})
    void invalidPathOrPaginationValuesAreRejected(String suffix) throws Exception {
        mvc.perform(get(ROOT + suffix).header("X-User-Id", USER))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
        verifyNoInteractions(checkouts);
    }
}
