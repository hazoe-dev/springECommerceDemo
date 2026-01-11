package dev.hazoe.springecom.repo;

import dev.hazoe.springecom.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepo extends JpaRepository<Product, Long> {
    boolean existsByName(String macBookProM3);

    @Query(value = """
                SELECT *, ts_rank(search_vector, plainto_tsquery('english', :keyword)) AS rank
                FROM product
                WHERE search_vector @@ plainto_tsquery('english', :keyword)
                ORDER BY rank DESC
            """, nativeQuery = true)
    List<Product> searchProducts(@Param("keyword") String keyword);

    //Concurrency-safe solution = atomic SQL: prevents two orders from overselling the same product.
    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
                UPDATE Product p
                SET p.stockQuantity = p.stockQuantity - :qty
                WHERE p.id = :id AND p.stockQuantity >= :qty
            """)
    int decreaseStock(Long id, int qty);
}
