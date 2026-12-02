package com.shramii.dto.response;

public class PaymentOrderResponse {

    private String razorpayOrderId;
    private Long amount;
    private String currency;
    private String keyId;

    public PaymentOrderResponse(String razorpayOrderId,
                                Long amount,
                                String currency,
                                String keyId) {
        this.razorpayOrderId = razorpayOrderId;
        this.amount = amount;
        this.currency = currency;
        this.keyId = keyId;
    }

    public String getRazorpayOrderId() {
        return razorpayOrderId;
    }

    public Long getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getKeyId() {
        return keyId;
    }
}