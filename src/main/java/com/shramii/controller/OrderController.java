
package com.shramii.controller;

import com.shramii.dto.request.AssignOrderRequest;
import com.shramii.dto.request.CreateOrderRequest;
import com.shramii.dto.request.UpdateOrderStatusRequest;
import com.shramii.dto.response.OrderResponse;
import com.shramii.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // CUSTOMER: Create an order
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public OrderResponse createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            Authentication authentication) {

        return orderService.createOrder(
                authentication.getName(), request);
    }

    // CUSTOMER: View own orders
    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Page<OrderResponse> getMyOrders(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return orderService.getCustomerOrders(
                authentication.getName(), pageNumber(page), pageSize(size));
    }

    // AGENT: View assigned orders
    @GetMapping("/assigned")
    @PreAuthorize("hasRole('AGENT')")
    public Page<OrderResponse> getAssignedOrders(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return orderService.getAgentOrders(
                authentication.getName(), pageNumber(page), pageSize(size));
    }

    // ADMIN: View all orders
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<OrderResponse> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return orderService.getAllOrders(pageNumber(page), pageSize(size));
    }

    // ADMIN: Assign order to agent
    @PatchMapping("/{orderId}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public OrderResponse assignOrder(
            @PathVariable Long orderId,
            @Valid @RequestBody AssignOrderRequest request) {

        return orderService.assignOrder(orderId, request.getAgentId());
    }
    @GetMapping("/{orderId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public OrderResponse getCustomerOrder(
            @PathVariable Long orderId,
            Authentication authentication) {

        return orderService.getCustomerOrder(
                orderId,
                authentication.getName()
        );
    }

    // AGENT: Update delivery status
    @PatchMapping("/{orderId}/status")
    @PreAuthorize("hasRole('AGENT')")
    public OrderResponse updateStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request,
            Authentication authentication) {

        return orderService.updateStatus(
                orderId, authentication.getName(), request.getStatus());
    }

    private int pageNumber(int page) {
        return Math.max(page, 0);
    }

    private int pageSize(int size) {
        return Math.min(Math.max(size, 1), 100);
    }
}
