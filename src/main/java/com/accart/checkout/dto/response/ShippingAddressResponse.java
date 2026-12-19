package com.accart.checkout.dto.response;

public record ShippingAddressResponse(String name, String phone, String line1, String line2,
                                      String city, String province, String postalCode, String country) {
    @Override
    public String toString() { return "ShippingAddressResponse[redacted]"; }
}
