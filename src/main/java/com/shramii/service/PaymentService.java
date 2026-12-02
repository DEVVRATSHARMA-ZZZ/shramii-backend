
package com.shramii.service;

import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import com.shramii.dto.request.VerifyPaymentRequest;
import com.shramii.dto.response.PaymentOrderResponse;
import com.shramii.entity.Payment;
import com.shramii.enums.PaymentStatus;
import com.shramii.repository.OrderRepository;
import com.shramii.repository.PaymentRepository;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;

    @Value("${razorpay.key-id:}")
    private String keyId;

    @Value("${razorpay.key-secret:}")
    private String keySecret;

    public PaymentService(PaymentRepository paymentRepository,
                          OrderRepository orderRepository) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
    }

    // CREATE RAZORPAY PAYMENT ORDER
    @Transactional
    public PaymentOrderResponse createPaymentOrder(Long orderId, String email) {

        // 1. Find the order and verify customer ownership.
        com.shramii.entity.Order order = orderRepository
                .findByIdAndCustomerEmail(orderId, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));

        // 2. Check Razorpay credentials.
        if (keyId == null || keyId.isBlank()
                || keySecret == null || keySecret.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Razorpay credentials are not configured");
        }

        // 3. Check whether payment already exists.
        var existingPayment = paymentRepository.findByOrderId(orderId);

        if (existingPayment.isPresent()) {
            Payment payment = existingPayment.get();

            if (payment.getStatus() == PaymentStatus.PAID) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Order is already paid");
            }

            if (payment.getStatus() == PaymentStatus.PENDING) {
                long existingAmount = payment.getAmount()
                        .multiply(BigDecimal.valueOf(100))
                        .longValueExact();

                return new PaymentOrderResponse(
                        payment.getRazorpayOrderId(),
                        existingAmount,
                        "INR",
                        keyId
                );
            }
        }

        try {
            // 4. Convert rupees into paise.
            long amountInPaise = order.getAmount()
                    .setScale(2, RoundingMode.UNNECESSARY)
                    .multiply(BigDecimal.valueOf(100))
                    .longValueExact();

            // 5. Create Razorpay order.
            RazorpayClient client = new RazorpayClient(keyId, keySecret);

            JSONObject razorpayRequest = new JSONObject();
            razorpayRequest.put("amount", amountInPaise);
            razorpayRequest.put("currency", "INR");
            razorpayRequest.put("receipt", "order_" + orderId);

            com.razorpay.Order razorpayOrder =
                    client.orders.create(razorpayRequest);

            // 6. Save payment in PostgreSQL.
            Payment payment = new Payment();
            payment.setOrder(order);
            payment.setRazorpayOrderId(
                    razorpayOrder.get("id").toString());
            payment.setAmount(order.getAmount());
            payment.setStatus(PaymentStatus.PENDING);

            paymentRepository.save(payment);

            // 7. Return payment details.
            return new PaymentOrderResponse(
                    payment.getRazorpayOrderId(),
                    amountInPaise,
                    "INR",
                    keyId
            );

        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to create Razorpay payment order");
        }
    }

    // VERIFY RAZORPAY PAYMENT
    @Transactional
    public void verifyPayment(String email, VerifyPaymentRequest request) {

        // 1. Find payment using Razorpay order ID.
        Payment payment = paymentRepository
                .findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Payment order not found"));

        // 2. Verify customer ownership.
        if (!payment.getOrder().getCustomer().getEmail().equals(email)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot verify this payment");
        }

        // 3. Handle repeated verification.
        if (payment.getStatus() == PaymentStatus.PAID) {
            if (request.getRazorpayPaymentId()
                    .equals(payment.getRazorpayPaymentId())) {
                return;
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment is already completed");
        }

        // 4. Check Razorpay secret.
        if (keySecret == null || keySecret.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Razorpay credentials are not configured");
        }

        try {
            // 5. Prepare signature verification data.
            JSONObject options = new JSONObject();
            options.put("razorpay_order_id",
                    payment.getRazorpayOrderId());
            options.put("razorpay_payment_id",
                    request.getRazorpayPaymentId());
            options.put("razorpay_signature",
                    request.getRazorpaySignature());

            // 6. Verify signature using Razorpay SDK.
            boolean verified = Utils.verifyPaymentSignature(options, keySecret);

            if (!verified) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid payment signature"
                );
            }

            // 7. Mark payment as PAID only after verification.
            payment.setRazorpayPaymentId(
                    request.getRazorpayPaymentId());
            payment.setStatus(PaymentStatus.PAID);

            paymentRepository.save(payment);

        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment verification failed");
        }
    }
}
