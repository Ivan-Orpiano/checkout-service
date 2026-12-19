package com.accart.checkout.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class ShippingAddress {
    @Column(name = "shipping_name", nullable = false, length = 160)
    private String name;

    @Column(name = "shipping_phone", nullable = false, length = 32)
    private String phone;

    @Column(name = "shipping_line1", nullable = false)
    private String line1;

    @Column(name = "shipping_line2")
    private String line2;

    @Column(name = "shipping_city", nullable = false, length = 120)
    private String city;

    @Column(name = "shipping_province", nullable = false, length = 120)
    private String province;

    @Column(name = "shipping_postal_code", nullable = false, length = 20)
    private String postalCode;

    @Column(name = "shipping_country", nullable = false, length = 2)
    private String country;
}
