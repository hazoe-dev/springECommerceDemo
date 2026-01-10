package dev.hazoe.springecom.service;

import dev.hazoe.springecom.model.dto.OrderRequest;
import dev.hazoe.springecom.model.dto.OrderResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderService {

    public OrderResponse createOrder(OrderRequest orderRequest) {
        return null;
    }

    public List<OrderResponse> getAllOrders() {
        return List.of();
    }
}
