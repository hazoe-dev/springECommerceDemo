package dev.hazoe.springecom.service;

import dev.hazoe.springecom.exception.InsufficientStockException;
import dev.hazoe.springecom.exception.ResourceNotFoundException;
import dev.hazoe.springecom.model.Order;
import dev.hazoe.springecom.model.OrderItem;
import dev.hazoe.springecom.model.Product;
import dev.hazoe.springecom.model.dto.OrderItemRequest;
import dev.hazoe.springecom.model.dto.OrderItemResponse;
import dev.hazoe.springecom.model.dto.OrderRequest;
import dev.hazoe.springecom.model.dto.OrderResponse;
import dev.hazoe.springecom.dao.OrderRepo;
import dev.hazoe.springecom.dao.ProductRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepo orderRepo;
    private final ProductRepo productRepo;

    @Autowired
    public OrderService(OrderRepo orderRepo, ProductRepo productRepo) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
    }

    //All operations succeed → commit
    //Any exception → rollback everything
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public OrderResponse placeOrder(OrderRequest request) {
        Order order = new Order();

        //business-friendly
        String orderId = "ORD-" + System.currentTimeMillis();
        order.setOrderId(orderId);
        order.setCustomerName(request.customerName());
        order.setOrderDate(LocalDate.now());
        order.setEmail(request.email());
        order.setStatus("PLACED");

        //'for' loop for debugging
        for (OrderItemRequest itemRequest : request.items()) {

            // 1️⃣ Validate existence only
            Product product = productRepo.findById(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

            // 2️⃣ Atomic stock update
            //[p.getStock() >= qty] decision by DB
            int updated = productRepo.decreaseStock(product.getId(), itemRequest.quantity());
            if (updated == 0) {
                throw new InsufficientStockException(
                        "Insufficient stock for product: " + product.getName()
                );
            }

            // 3️⃣ Create order item (no stock logic here)
            OrderItem orderItem = OrderItem.builder()
                    .product(product)
                    .quantity(itemRequest.quantity())
                    .build();

            order.addOrderItem(orderItem);
        }

        Order savedOrder = orderRepo.save(order);

        return getOrderResponse(savedOrder);
    }

    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public List<OrderResponse> getAllOrders() {
        return orderRepo.findAllWithItems()
                .stream()
                .map(this::getOrderResponse)
                .toList();
    }

    private OrderResponse getOrderResponse(Order order) {
        //N+1 queries problem can happen by order.getOrderItems()
        List<OrderItemResponse> itemResponseList = order.getOrderItems()
                .stream()
                .map(orderItem -> new OrderItemResponse(
                        orderItem.getProduct().getName(),
                        orderItem.getQuantity(),
                        orderItem.getTotalPrice()
                ))
                .toList();
        return new OrderResponse(
                order.getOrderId(),
                order.getCustomerName(),
                order.getEmail(),
                order.getStatus(),
                order.getOrderDate(),
                itemResponseList
        );
    }
}
