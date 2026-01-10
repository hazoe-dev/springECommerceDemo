package dev.hazoe.springecom.controller;

import dev.hazoe.springecom.model.dto.OrderRequest;
import dev.hazoe.springecom.model.dto.OrderResponse;
import dev.hazoe.springecom.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api")
@CrossOrigin({"http://localhost:5173/"})
public class OrderController {
    private final OrderService service;


    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping("orders/place")
    public ResponseEntity<OrderResponse> placeOrder(@RequestBody OrderRequest orderRequest) {
        OrderResponse orderResponse =  service.createOrder(orderRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderResponse);
    }

    @GetMapping("orders")
    public ResponseEntity<List<OrderResponse>> getAllOrders() {
        List<OrderResponse> responses = service.getAllOrders();
        return ResponseEntity.ok(responses);
    }
}
