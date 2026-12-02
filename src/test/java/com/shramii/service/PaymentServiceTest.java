
package com.shramii.service;

import com.razorpay.Utils;
import com.shramii.dto.request.VerifyPaymentRequest;
import com.shramii.entity.Order;
import com.shramii.entity.Payment;
import com.shramii.entity.User;
import com.shramii.enums.PaymentStatus;
import com.shramii.repository.OrderRepository;
import com.shramii.repository.PaymentRepository;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(
                paymentRepository, orderRepository);

        ReflectionTestUtils.setField(
                paymentService, "keySecret", "test-secret");
    }

    private VerifyPaymentRequest createRequest() {
        VerifyPaymentRequest request = new VerifyPaymentRequest();
        request.setRazorpayOrderId("order_test123");
        request.setRazorpayPaymentId("pay_test123");
        request.setRazorpaySignature("test_signature");
        return request;
    }

    private Payment createPendingPayment(String customerEmail) {
        Payment payment = mock(Payment.class);
        Order order = mock(Order.class);
        User customer = mock(User.class);

        when(payment.getOrder()).thenReturn(order);
        when(payment.getStatus()).thenReturn(PaymentStatus.PENDING);
        when(order.getCustomer()).thenReturn(customer);
        when(customer.getEmail()).thenReturn(customerEmail);

        return payment;
    }

    @Test
    void verifyPaymentShouldMarkPaymentAsPaidWhenSignatureIsValid() {

        Payment payment = createPendingPayment("customer@test.com");

        when(paymentRepository.findByRazorpayOrderId("order_test123"))
                .thenReturn(Optional.of(payment));

        try (MockedStatic<Utils> mockedUtils = mockStatic(Utils.class)) {

            mockedUtils.when(() ->
                            Utils.verifyPaymentSignature(
                                    any(JSONObject.class), eq("test-secret")))
                    .thenReturn(true);

            assertDoesNotThrow(() ->
                    paymentService.verifyPayment(
                            "customer@test.com", createRequest()));

            verify(payment).setRazorpayPaymentId("pay_test123");
            verify(payment).setStatus(PaymentStatus.PAID);
            verify(paymentRepository).save(payment);
        }
    }

    @Test
    void verifyPaymentShouldRejectInvalidSignature() {

        Payment payment = createPendingPayment("customer@test.com");

        when(paymentRepository.findByRazorpayOrderId("order_test123"))
                .thenReturn(Optional.of(payment));

        try (MockedStatic<Utils> mockedUtils = mockStatic(Utils.class)) {

            mockedUtils.when(() ->
                            Utils.verifyPaymentSignature(
                                    any(JSONObject.class), eq("test-secret")))
                    .thenReturn(false);

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> paymentService.verifyPayment(
                            "customer@test.com", createRequest()));

            assertEquals(HttpStatus.BAD_REQUEST,
                    exception.getStatusCode());

            verify(paymentRepository, never()).save(any());
        }
    }

    @Test
    void verifyPaymentShouldRejectAnotherCustomersPayment() {

        Payment payment = createPendingPayment("another@test.com");

        when(paymentRepository.findByRazorpayOrderId("order_test123"))
                .thenReturn(Optional.of(payment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.verifyPayment(
                        "customer@test.com", createRequest()));

        assertEquals(HttpStatus.FORBIDDEN,
                exception.getStatusCode());

        verify(paymentRepository, never()).save(any());
    }
}
