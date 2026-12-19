package com.accart.checkout.controller;

import com.accart.checkout.security.HeaderCurrentUserProvider;
import com.accart.checkout.security.UnavailableCurrentUserProvider;
import com.accart.checkout.service.CheckoutService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CheckoutController.class)
@Import({HeaderCurrentUserProvider.class, UnavailableCurrentUserProvider.class})
@ActiveProfiles("test")
class CheckoutIdentityDisabledTest {
    @Autowired MockMvc mvc;
    @MockitoBean CheckoutService checkouts;

    @Test
    void userHeaderCannotAuthenticateOutsideLocalProfile() throws Exception {
        mvc.perform(get("/api/checkouts").header("X-User-Id", UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
        verifyNoInteractions(checkouts);
    }
}
