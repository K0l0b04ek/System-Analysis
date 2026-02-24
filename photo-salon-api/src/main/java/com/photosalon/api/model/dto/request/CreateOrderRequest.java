package com.photosalon.api.model.dto;

import lombok.*;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class CreateOrderRequest {
    private Long customerId;
    private String deliveryAddress;

    @Builder.Default
    private List<OrderItemRequest> items = List.of();

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class OrderItemRequest {
        private Long photoId;
        private String printFormat;
        private String paperType;
        private Integer quantity;
    }
}