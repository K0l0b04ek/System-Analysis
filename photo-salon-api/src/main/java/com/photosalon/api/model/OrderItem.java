package com.photosalon.api.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "order_item")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class OrderItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "photo_id")
    private Photo photo;

    private String printFormat; // 10x15, 15x21, A4
    private String paperType;   // glossy, matte
    private Integer quantity;
    private Double price;
}