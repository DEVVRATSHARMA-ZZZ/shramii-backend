package com.shramii.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class CreateOrderRequest {

    @NotBlank
    @Size(max = 250)
    private String description;

    @NotBlank
    @Size(max = 500)
    private String deliveryAddress;

    @NotNull
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal amount;

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public void setDeliveryAddress(String deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}