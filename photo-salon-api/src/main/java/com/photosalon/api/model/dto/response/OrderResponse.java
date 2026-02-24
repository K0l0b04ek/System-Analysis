package com.photosalon.api.model.dto;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class OrderResponse {
    private Long orderId;
    private Long customerId;
    private String status;
    private Double totalPrice;
    private String deliveryAddress;
    private LocalDateTime createdAt;
    private List<OrderItemResponse> items;

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class OrderItemResponse {
        private Long photoId;
        private String printFormat;
        private String paperType;
        private Integer quantity;
        private Double price;
    }
}