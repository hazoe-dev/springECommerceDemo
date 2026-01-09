package dev.hazoe.springecom.model.dto;

public record OrderItemRequest(
        int productId,
        int quantity
) {
}
