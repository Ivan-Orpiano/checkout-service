package com.accart.checkout.dto.response;

import java.util.List;

public record CheckoutPageResponse(List<CheckoutResponse> content, int page, int size,
                                   long totalElements, int totalPages) {
}
