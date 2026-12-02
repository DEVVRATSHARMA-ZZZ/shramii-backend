
package com.shramii.websocket;

import com.shramii.entity.LocationHistory;
import com.shramii.repository.LocationRepository;
import com.shramii.repository.OrderRepository;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.Instant;

@Controller
public class LocationController {

    private final LocationRepository locationRepository;
    private final OrderRepository orderRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public LocationController(
            LocationRepository locationRepository,
            OrderRepository orderRepository,
            SimpMessagingTemplate messagingTemplate) {
        this.locationRepository = locationRepository;
        this.orderRepository = orderRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/location")
    public void updateLocation(
            LocationUpdateRequest request,
            Principal principal) {

        if (principal == null) {
            throw new AccessDeniedException("Not authenticated");
        }

        if (request.latitude() < -90 || request.latitude() > 90 ||
                request.longitude() < -180 || request.longitude() > 180) {
            throw new IllegalArgumentException("Invalid coordinates");
        }

        String agentEmail = principal.getName();

        // Confirm this agent is assigned to this order
        orderRepository.findByIdAndAgentEmail(
                request.orderId(), agentEmail
        ).orElseThrow(() ->
                new AccessDeniedException(
                        "You are not assigned to this order"));

        // Store location history in MongoDB
        LocationHistory saved = locationRepository.save(
                new LocationHistory(
                        request.orderId(),
                        agentEmail,
                        request.latitude(),
                        request.longitude()
                )
        );

        // Send live location to subscribers
        LocationUpdateResponse response = new LocationUpdateResponse(
                saved.getOrderId(),
                saved.getLatitude(),
                saved.getLongitude(),
                saved.getRecordedAt()
        );

        messagingTemplate.convertAndSend(
                "/topic/order/" + request.orderId(),
                response
        );
    }

    public record LocationUpdateRequest(
            Long orderId,
            double latitude,
            double longitude
    ) {}

    public record LocationUpdateResponse(
            Long orderId,
            double latitude,
            double longitude,
            Instant recordedAt
    ) {}
}
