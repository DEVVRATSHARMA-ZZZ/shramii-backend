package com.shramii.dto.response;

import com.shramii.enums.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OrderResponse {

    private Long id;
    private String description;
    private String deliveryAddress;
    private BigDecimal amount;
    private OrderStatus status;
    private String customerEmail;
    private String agentEmail;
    private LocalDateTime createdAt;

    public OrderResponse(Long id, String description,
                         String deliveryAddress, BigDecimal amount,
                         OrderStatus status, String customerEmail,
                         String agentEmail, LocalDateTime createdAt) {
        this.id = id;
        this.description = description;
        this.deliveryAddress = deliveryAddress;
        this.amount = amount;
        this.status = status;
        this.customerEmail = customerEmail;
        this.agentEmail = agentEmail;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getDescription() { return description; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public BigDecimal getAmount() { return amount; }
    public OrderStatus getStatus() { return status; }
    public String getCustomerEmail() { return customerEmail; }
    public String getAgentEmail() { return agentEmail; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}