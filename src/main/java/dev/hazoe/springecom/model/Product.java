package dev.hazoe.springecom.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Digits;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;   // use Integer, not int

    @Column(nullable = false, unique = true)
    private String name;

    @Column(length = 1000)
    private String description;

    private String brand;

    @Digits(fraction = 17, integer = 2)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    private String category;

    private LocalDate releaseDate;

    private boolean productAvailable;

    private int stockQuantity;

    private String imageName;

    private String imageType;

    private byte[] imageData;

    public Product(Integer id) {
        this.id = id;
    }
}
