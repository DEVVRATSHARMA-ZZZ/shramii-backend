
package com.shramii.controller;

import com.shramii.dto.request.VerifyPaymentRequest;
import com.shramii.dto.response.PaymentOrderResponse;
import com.shramii.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Create Razorpay payment order
    @PostMapping("/create/{orderId}")
    public ResponseEntity<PaymentOrderResponse> createPaymentOrder(
            @PathVariable Long orderId,
            Authentication authentication) {

        String email = authentication.getName();

        PaymentOrderResponse response =
                paymentService.createPaymentOrder(orderId, email);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Verify Razorpay payment
    @PostMapping("/verify")
    public ResponseEntity<Map<String, String>> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        paymentService.verifyPayment(email, request);

        return ResponseEntity.ok(
                Map.of("message", "Payment verified successfully"));
    }
}
