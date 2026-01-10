package dev.hazoe.springecom.model.dto;

public record OrderItemRequest(
        long productId,
        int quantity
) {
}
