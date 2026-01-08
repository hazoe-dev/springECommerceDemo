package dev.hazoe.springecom.config;

import dev.hazoe.springecom.model.Product;
import dev.hazoe.springecom.repo.ProductRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
@Transactional
@Profile("dev")
public class ProductDataInitializer implements CommandLineRunner {

    private final ProductRepo productRepository;

    @Override
    public void run(String... args) {

        if (!productRepository.existsByName("MacBook Pro M3")) {
            productRepository.saveAll(List.of(
                    createMacBook(),
                    createIPhone(),
                    createGalaxy(),
                    createSonyHeadphones(),
                    createLogitechMouse()
            ));
        }
    }

    private Product createMacBook() {
        return new Product(
                null,
                "MacBook Pro M3",
                "Apple MacBook Pro with M3 chip, 16GB RAM, 512GB SSD.",
                "Apple",
                new BigDecimal("2499.99"),
                "Laptop",
                LocalDate.now(),
                true,
                15,
                null,
                null,
                null
        );
    }

    private Product createIPhone() {
        return new Product(
                null,
                "iPhone 15 Pro",
                "Apple iPhone 15 Pro with A17 chip and titanium body.",
                "Apple",
                new BigDecimal("1199.00"),
                "Smartphone",
                LocalDate.now(),
                true,
                30,
                null,
                null,
                null
        );
    }

    private Product createGalaxy() {
        return new Product(
                null,
                "Samsung Galaxy S24 Ultra",
                "Samsung flagship smartphone with 200MP camera.",
                "Samsung",
                new BigDecimal("1299.99"),
                "Smartphone",
                LocalDate.now(),
                true,
                25,
                null,
                null,
                null
        );
    }

    private Product createSonyHeadphones() {
        return new Product(
                null,
                "Sony WH-1000XM5",
                "Industry-leading noise cancelling wireless headphones.",
                "Sony",
                new BigDecimal("399.99"),
                "Headphones",
                LocalDate.now(),
                true,
                40,
                null,
                null,
                null
        );
    }

    private Product createLogitechMouse() {
        return new Product(
                null,
                "Logitech MX Master 3S",
                "Advanced wireless mouse for productivity and developers.",
                "Logitech",
                new BigDecimal("99.99"),
                "Accessories",
                LocalDate.now(),
                true,
                60,
                null,
                null,
                null
        );
    }
}

