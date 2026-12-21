package com.accart.checkout.controller;

import com.accart.checkout.dto.request.CreateCheckoutRequest;
import com.accart.checkout.dto.response.CheckoutPageResponse;
import com.accart.checkout.dto.response.CheckoutResponse;
import com.accart.checkout.exception.CheckoutException;
import com.accart.checkout.security.CurrentUserProvider;
import com.accart.checkout.service.CheckoutService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/checkouts")
@RequiredArgsConstructor
public class CheckoutController {
    private final CheckoutService checkouts;
    private final CurrentUserProvider currentUser;

    @PostMapping
    public ResponseEntity<CheckoutResponse> create(@Valid @RequestBody CreateCheckoutRequest request) {
        var created = checkouts.create(currentUser.currentUserId(), request);
        return ResponseEntity.created(URI.create("/api/checkouts/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public CheckoutResponse get(@PathVariable UUID id) {
        return checkouts.get(currentUser.currentUserId(), id);
    }

    @GetMapping
    public CheckoutPageResponse list(@RequestParam(defaultValue = "0") @Min(0) int page,
                                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        if ((long) page * size > Integer.MAX_VALUE) {
            throw new CheckoutException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Page offset is too large");
        }
        return checkouts.list(currentUser.currentUserId(), page, size);
    }

    @PatchMapping("/{id}/cancel")
    public CheckoutResponse cancel(@PathVariable UUID id) {
        return checkouts.cancel(currentUser.currentUserId(), id);
    }
}
