
package com.shramii.repository;

import com.shramii.entity.LocationHistory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface LocationRepository
        extends MongoRepository<LocationHistory, String> {

    List<LocationHistory> findByOrderIdOrderByRecordedAtDesc(Long orderId);
}
