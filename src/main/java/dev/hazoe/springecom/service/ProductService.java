package dev.hazoe.springecom.service;

import dev.hazoe.springecom.exception.FileStorageException;
import dev.hazoe.springecom.exception.ResourceNotFoundException;
import dev.hazoe.springecom.model.Product;
import dev.hazoe.springecom.dao.ProductRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepo productRepo;

    @Autowired
    public ProductService(ProductRepo productRepo) {
        this.productRepo = productRepo;
    }

    public List<Product> getAllProducts() {
        return productRepo.findAll();
    }

    public Product getProduct(long id) {
        return productRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Product saveProduct(Product product, MultipartFile image) {
        processImage(product, image);
        return productRepo.save(product);
    }

    private static void processImage(Product product, MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return;
        }

        product.setImageName(image.getOriginalFilename());
        product.setImageType(image.getContentType());
        try {
            product.setImageData(image.getBytes());
        } catch (IOException e) {
            throw new FileStorageException("Cannot store image", e);
        }
    }

    //optimize with hibernate > existsById and deleteById
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteProduct(long id) {
        Product product = productRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("product not found"));
        //check cascade
        productRepo.delete(product);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Product updateProduct(long id, Product product, MultipartFile image) {
        Product existing = productRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("product not found"));

        //not reuse save, allow to update permitted properties
        applyUpdates(product, existing);

        processImage(existing, image);
        return productRepo.save(existing);
    }

    private static void applyUpdates(Product product, Product existing) {
        existing.setName(product.getName());
        existing.setDescription(product.getDescription());
        existing.setBrand(product.getBrand());
        existing.setCategory(product.getCategory());
        existing.setPrice(product.getPrice());
        existing.setReleaseDate(product.getReleaseDate());
        existing.setStockQuantity(product.getStockQuantity());
        existing.setProductAvailable(product.isProductAvailable());
    }

    public List<Product> searchProducts(String keyword) {
        if(keyword==null || keyword.isBlank()){
            return Collections.emptyList();//singleton object
        }
        return productRepo.searchProducts(keyword);
    }
}
