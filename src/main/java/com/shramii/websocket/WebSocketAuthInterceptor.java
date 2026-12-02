
package com.shramii.websocket;

import com.shramii.entity.User;
import com.shramii.enums.Role;
import com.shramii.repository.OrderRepository;
import com.shramii.repository.UserRepository;
import com.shramii.security.JwtService;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public WebSocketAuthInterceptor(
            JwtService jwtService,
            UserRepository userRepository,
            OrderRepository orderRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message, StompHeaderAccessor.class);

        if (accessor == null) {
            return message;
        }
        System.out.println("========== WEBSOCKET DEBUG ==========");
        System.out.println("Command: " + accessor.getCommand());
        System.out.println("Destination: " + accessor.getDestination());
        System.out.println("User: " + accessor.getUser());
        System.out.println("=====================================");
        // Authenticate the WebSocket connection
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {

            String header = accessor.getFirstNativeHeader("Authorization");

            if (header == null || !header.startsWith("Bearer ")) {
                throw new AccessDeniedException("Missing JWT token");
            }

            String token = header.substring(7);

            if (!jwtService.isTokenValid(token)) {
                throw new AccessDeniedException("Invalid or expired JWT");
            }

            String email = jwtService.extractEmail(token);

            User user = userRepository.findByEmail(email)
                    .orElseThrow(() ->
                            new AccessDeniedException("User not found"));

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            email,
                            null,
                            List.of(new SimpleGrantedAuthority(
                                    "ROLE_" + user.getRole().name()))
                    );

            accessor.setUser(authentication);
        }

        // Verify customer ownership before allowing subscription
        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {

            String destination = accessor.getDestination();

            if (destination != null &&
                    destination.startsWith("/topic/order/")) {

                if (accessor.getUser() == null) {
                    throw new AccessDeniedException("Not authenticated");
                }

                String email = accessor.getUser().getName();

                User user = userRepository.findByEmail(email)
                        .orElseThrow(() ->
                                new AccessDeniedException("User not found"));

                if (user.getRole() != Role.CUSTOMER) {
                    throw new AccessDeniedException(
                            "Only customers can subscribe to order tracking");
                }

                try {
                    Long orderId = Long.parseLong(
                            destination.substring("/topic/order/".length()));

                    boolean ownsOrder =
                            orderRepository.existsByIdAndCustomerEmail(
                                    orderId, email);

                    if (!ownsOrder) {
                        throw new AccessDeniedException(
                                "You cannot track this order");
                    }

                } catch (NumberFormatException exception) {
                    throw new AccessDeniedException("Invalid order ID");
                }
            }
        }

        return message;
    }
}
