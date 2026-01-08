package dev.hazoe.springecom.repo;

import dev.hazoe.springecom.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepo extends JpaRepository<Product, Integer> {
    boolean existsByName(String macBookProM3);
}
