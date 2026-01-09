package dev.hazoe.springecom.model.dto;

import java.util.List;

public record OrderRequest(
        int customerName,
        String email,
        List<OrderItemResponse> items
) {
}
