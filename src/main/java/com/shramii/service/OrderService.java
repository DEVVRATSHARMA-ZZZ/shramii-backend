
package com.shramii.service;
import com.shramii.exception.ResourceNotFoundException;
import com.shramii.dto.request.CreateOrderRequest;
import com.shramii.dto.response.OrderResponse;
import com.shramii.entity.Order;
import com.shramii.entity.User;
import com.shramii.enums.OrderStatus;
import com.shramii.enums.Role;
import com.shramii.repository.OrderRepository;
import com.shramii.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public OrderService(OrderRepository orderRepository,
                        UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public OrderResponse getCustomerOrder(Long orderId, String email) {

        Order order = orderRepository
                .findByIdAndCustomerEmail(orderId, email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found"
                ));

        return toResponse(order);
    }

    // Customer creates an order
    @Transactional
    public OrderResponse createOrder(String email, CreateOrderRequest request) {

        User customer = getUser(email);

        if (customer.getRole() != Role.CUSTOMER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Only customers can create orders");
        }

        Order order = new Order();
        order.setDescription(request.getDescription());
        order.setDeliveryAddress(request.getDeliveryAddress());
        order.setAmount(request.getAmount());
        order.setCustomer(customer);
        order.setStatus(OrderStatus.PENDING);

        return toResponse(orderRepository.save(order));
    }

    // Customer sees only their own orders
    @Transactional(readOnly = true)
    public Page<OrderResponse> getCustomerOrders(
            String email, int page, int size) {

        return orderRepository.findByCustomerEmail(
                        email, PageRequest.of(page, size))
                .map(this::toResponse);
    }

    // Agent sees only orders assigned to them
    @Transactional(readOnly = true)
    public Page<OrderResponse> getAgentOrders(
            String email, int page, int size) {

        return orderRepository.findByAgentEmail(
                        email, PageRequest.of(page, size))
                .map(this::toResponse);
    }

    // Admin sees all orders
    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(int page, int size) {

        return orderRepository.findAll(PageRequest.of(page, size))
                .map(this::toResponse);
    }

    // Admin assigns an order to an agent
    @Transactional
    public OrderResponse assignOrder(Long orderId, Long agentId) {

        Order order = getOrder(orderId);
        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Agent not found"));

        if (agent.getRole() != Role.AGENT) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Selected user is not an agent");
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only pending orders can be assigned");
        }

        order.setAgent(agent);
        order.setStatus(OrderStatus.ASSIGNED);

        return toResponse(orderRepository.save(order));
    }

    // Agent updates the status of their assigned order
    @Transactional
    public OrderResponse updateStatus(
            Long orderId, String email, OrderStatus newStatus) {

        Order order = getOrder(orderId);

        if (order.getAgent() == null ||
                !order.getAgent().getEmail().equals(email)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not assigned to this order");
        }

        boolean validTransition =
                (order.getStatus() == OrderStatus.ASSIGNED
                        && newStatus == OrderStatus.PICKED_UP)
                        || (order.getStatus() == OrderStatus.PICKED_UP
                        && newStatus == OrderStatus.IN_TRANSIT)
                        || (order.getStatus() == OrderStatus.IN_TRANSIT
                        && newStatus == OrderStatus.DELIVERED);

        if (!validTransition) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order status transition");
        }

        order.setStatus(newStatus);

        return toResponse(orderRepository.save(order));
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found"));
    }

    private Order getOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));
    }

    private OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getDescription(),
                order.getDeliveryAddress(),
                order.getAmount(),
                order.getStatus(),
                order.getCustomer().getEmail(),
                order.getAgent() != null
                        ? order.getAgent().getEmail() : null,
                order.getCreatedAt()
        );
    }
}
