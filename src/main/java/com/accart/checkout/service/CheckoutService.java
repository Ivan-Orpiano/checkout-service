package com.accart.checkout.service;

import com.accart.checkout.dto.request.CreateCheckoutRequest;
import com.accart.checkout.dto.response.CheckoutPageResponse;
import com.accart.checkout.dto.response.CheckoutResponse;

import java.util.UUID;

public interface CheckoutService {
    CheckoutResponse create(UUID userId, CreateCheckoutRequest request);
    CheckoutResponse get(UUID userId, UUID id);
    CheckoutPageResponse list(UUID userId, int page, int size);
    CheckoutResponse cancel(UUID userId, UUID id);
}
