
package com.shramii.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "location_history")
public class LocationHistory {

    @Id
    private String id;

    private Long orderId;
    private String agentEmail;
    private double latitude;
    private double longitude;

    @Indexed(expireAfter = "24h")
    private Instant recordedAt;

    public LocationHistory() {}

    public LocationHistory(Long orderId, String agentEmail,
                           double latitude, double longitude) {
        this.orderId = orderId;
        this.agentEmail = agentEmail;
        this.latitude = latitude;
        this.longitude = longitude;
        this.recordedAt = Instant.now();
    }

    public String getId() { return id; }
    public Long getOrderId() { return orderId; }
    public String getAgentEmail() { return agentEmail; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public Instant getRecordedAt() { return recordedAt; }
}
