
package com.shramii.repository;

import com.shramii.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"customer", "agent"})
    Page<Order> findByCustomerEmail(String email, Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "agent"})
    Page<Order> findByAgentEmail(String email, Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "agent"})
    Optional<Order> findByIdAndCustomerEmail(Long id, String email);

    boolean existsByIdAndCustomerEmail(Long id, String email);

    @EntityGraph(attributePaths = {"customer", "agent"})
    Optional<Order> findByIdAndAgentEmail(Long id, String email);

    @Override
    @EntityGraph(attributePaths = {"customer", "agent"})
    Page<Order> findAll(Pageable pageable);
}
