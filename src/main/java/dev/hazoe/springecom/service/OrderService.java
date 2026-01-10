package dev.hazoe.springecom.service;

import dev.hazoe.springecom.exception.ResourceNotFoundException;
import dev.hazoe.springecom.model.Order;
import dev.hazoe.springecom.model.OrderItem;
import dev.hazoe.springecom.model.Product;
import dev.hazoe.springecom.model.dto.OrderItemResponse;
import dev.hazoe.springecom.model.dto.OrderRequest;
import dev.hazoe.springecom.model.dto.OrderResponse;
import dev.hazoe.springecom.repo.OrderRepo;
import dev.hazoe.springecom.repo.ProductRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepo orderRepo;
    private final ProductRepo productRepo;

    @Autowired
    public OrderService(OrderRepo orderRepo, ProductRepo productRepo) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
    }

    public OrderResponse placeOrder(OrderRequest request) {
        Order order = new Order();

        String orderId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        order.setOrderId(orderId);
        order.setCustomerName(request.customerName());
        order.setOrderDate(LocalDate.now());
        order.setEmail(request.email());
        order.setStatus("PLACED");

        request.items().forEach(itemRequest -> {

            Product product = productRepo.findById(itemRequest.productId()).orElseThrow(
                    () -> new ResourceNotFoundException("Product not found")
            );

            OrderItem orderItem = OrderItem.builder()
                    .product(product)
                    .quantity(itemRequest.quantity())
                    .build();

            order.addOrderItem(orderItem);

            product.setStockQuantity(product.getStockQuantity() - itemRequest.quantity());
        });

        Order savedOrder = orderRepo.save(order);

        List<OrderItemResponse> itemResponseList = savedOrder.getOrderItems()
                .stream()
                .map(orderItem -> new OrderItemResponse(
                        orderItem.getProduct().getName(),
                        orderItem.getQuantity(),
                        orderItem.getTotalPrice()
                ))
                .toList();

        return new OrderResponse(
                savedOrder.getOrderId(),
                savedOrder.getCustomerName(),
                savedOrder.getEmail(),
                savedOrder.getStatus(),
                savedOrder.getOrderDate(),
                itemResponseList
        );
    }

    public List<OrderResponse> getAllOrders() {
        return List.of();
    }
}
