package dev.hazoe.springecom.repo;

import dev.hazoe.springecom.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepo extends JpaRepository<Product, Integer> {
    boolean existsByName(String macBookProM3);

    @Query(value = """
                SELECT *, ts_rank(search_vector, plainto_tsquery('english', :keyword)) AS rank
                FROM product
                WHERE search_vector @@ plainto_tsquery('english', :keyword)
                ORDER BY rank DESC
            """, nativeQuery = true)
    List<Product> searchProducts(@Param("keyword") String keyword);

}
