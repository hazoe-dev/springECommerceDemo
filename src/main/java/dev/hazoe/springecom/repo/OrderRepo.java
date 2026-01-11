package dev.hazoe.springecom.repo;

import dev.hazoe.springecom.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepo extends JpaRepository<Order, Long> {
    @Query("""
                SELECT DISTINCT o
                FROM Order o
                JOIN FETCH o.orderItems oi
                JOIN FETCH oi.product
            """)
    List<Order> findAllWithItems();

}
