package com.accart.checkout;

import com.accart.checkout.repository.CheckoutRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "local"})
class CheckoutServiceApplicationTests {
    private static final String ROOT = "/api/checkouts";
    private static final String USER = "X-User-Id";
    private static final String REQUEST = """
            {"currency":"PHP","paymentMethod":"COD",
             "shippingAddress":{"name":"Ana","phone":"+639171234567","line1":"1 Main",
                "city":"Manila","province":"Metro Manila","postalCode":"1000","country":"PH"},
             "items":[{"productId":"SKU-1","quantity":2}]}
            """;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired CheckoutRepository checkouts;
    @Autowired JdbcTemplate jdbc;

    private final UUID owner = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @Test
    void exposesOnlyHealth() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/info")).andExpect(status().isNotFound());
        mvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
    }

    @Test
    void ownerReadsPersistedAddressAndItemSnapshots() throws Exception {
        UUID id = create(owner);
        var saved = checkouts.findByIdAndUserId(id, owner).orElseThrow();
        assertThat(saved.getShippingAddress().getCity()).isEqualTo("Manila");
        assertThat(saved.getSubtotal()).isEqualByComparingTo("599.90");
        assertThat(saved.getShippingFee()).isEqualByComparingTo("50.00");
        assertThat(saved.getTotal()).isEqualByComparingTo("649.90");
        assertThat(checkouts.findByIdAndUserId(id, other)).isEmpty();

        mvc.perform(get(ROOT + "/{id}", id).header(USER, owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(owner.toString()))
                .andExpect(jsonPath("$.shippingAddress.postalCode").value("1000"))
                .andExpect(jsonPath("$.items[0].productName").value("Cotton shirt"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(299.95))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].lineTotal").value(599.90));
    }

    @Test
    void onlyTheOwnerCanReadAndCancelAPendingCheckoutOnce() throws Exception {
        String path = ROOT + "/" + create(owner);
        mvc.perform(get(path).header(USER, other)).andExpect(status().isNotFound());
        mvc.perform(patch(path + "/cancel").header(USER, other)).andExpect(status().isNotFound());
        mvc.perform(patch(path + "/cancel").header(USER, owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(patch(path + "/cancel").header(USER, owner)).andExpect(status().isConflict());
        mvc.perform(get(path).header(USER, owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"COMPLETED", "FAILED"})
    void cannotCancelAnAlreadyFinalCheckout(String state) throws Exception {
        var id = create(owner);
        jdbc.update("update checkouts set status = ? where id = ?", state, id.toString());
        mvc.perform(patch(ROOT + "/{id}/cancel", id).header(USER, owner))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CHECKOUT_NOT_PENDING"));
        assertThat(checkouts.findByIdAndUserId(id, owner).orElseThrow().getStatus().name()).isEqualTo(state);
    }

    @Test
    void pagesOnlyTheCurrentUsersCheckoutsNewestFirst() throws Exception {
        UUID first = create(owner);
        jdbc.update("update checkouts set created_at = '2020-01-01 00:00:00' where id = ?", first.toString());
        UUID second = create(owner);
        create(other);

        mvc.perform(get(ROOT + "?size=1").header(USER, owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(second.toString()))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(get(ROOT + "?page=1&size=1").header(USER, owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(first.toString()));
    }

    @Test
    void rejectsClientSuppliedTotalsAndPrices() throws Exception {
        submit(owner, REQUEST.replace("\"currency\"", "\"total\":0,\"currency\"")).andExpect(status().isBadRequest());
        submit(owner, REQUEST.replace("\"quantity\"", "\"unitPrice\":0,\"quantity\"")).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsFractionalQuantitiesAndUnknownProductsWithoutStoringThem() throws Exception {
        submit(owner, REQUEST.replace("\"quantity\":2", "\"quantity\":1.5")).andExpect(status().isBadRequest());
        submit(owner, REQUEST.replace("SKU-1", "missing")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("UNKNOWN_PRODUCT"));
        mvc.perform(get(ROOT).header(USER, owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    UUID create(UUID userId) throws Exception {
        var response = submit(userId, REQUEST).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.total").value(649.90))
                .andReturn().getResponse();
        return UUID.fromString(json.readTree(response.getContentAsString()).get("id").asString());
    }

    private ResultActions submit(UUID userId, String body) throws Exception {
        return mvc.perform(post(ROOT).header(USER, userId).contentType("application/json").content(body));
    }
}
