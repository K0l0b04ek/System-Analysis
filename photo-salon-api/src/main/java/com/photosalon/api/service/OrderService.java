package com.photosalon.api.service;

import com.photosalon.api.exception.ResourceNotFoundException;
import com.photosalon.api.model.*;
import com.photosalon.api.model.dto.CreateOrderRequest;
import com.photosalon.api.model.dto.OrderResponse;
import com.photosalon.api.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final PhotoRepository photoRepository;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        Order order = Order.builder()
                .customer(customer)
                .deliveryAddress(request.getDeliveryAddress())
                .status("NEW")
                .totalPrice(0.0)
                .build();

        double total = 0;
        for (var itemReq : request.getItems()) {
            Photo photo = photoRepository.findById(itemReq.getPhotoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Photo not found"));

            double itemPrice = calculateItemPrice(itemReq.getPrintFormat(), itemReq.getPaperType()) * itemReq.getQuantity();

            OrderItem item = OrderItem.builder()
                    .photo(photo)
                    .printFormat(itemReq.getPrintFormat())
                    .paperType(itemReq.getPaperType() != null ? itemReq.getPaperType() : "glossy")
                    .quantity(itemReq.getQuantity())
                    .price(itemPrice)
                    .build();

            order.addItem(item);
            total += itemPrice;
        }
        order.setTotalPrice(total);

        Order saved = orderRepository.save(order);
        return toResponse(saved);
    }

    public Optional<OrderResponse> getOrder(Long id) {
        return orderRepository.findById(id).map(this::toResponse);
    }

    public List<OrderResponse> getOrdersByCustomer(Long customerId) {
        return orderRepository.findByCustomerId(customerId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public OrderResponse updateStatus(Long orderId, String newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        List<String> validStatuses = List.of("NEW", "PRINTING", "READY", "DONE", "CANCELLED");
        if (!validStatuses.contains(newStatus)) {
            throw new IllegalArgumentException("Invalid status: " + newStatus);
        }

        order.setStatus(newStatus);
        return toResponse(orderRepository.save(order));
    }

    private double calculateItemPrice(String format, String paperType) {
        return switch (format) {
            case "10x15" -> 15.0;
            case "15x21" -> 25.0;
            case "A4" -> 50.0;
            default -> 20.0;
        } * ("matte".equals(paperType) ? 1.2 : 1.0);
    }

    private OrderResponse toResponse(Order order) {
        return OrderResponse.builder()
                .orderId(order.getId())
                .customerId(order.getCustomer().getId())
                .status(order.getStatus())
                .totalPrice(order.getTotalPrice())
                .deliveryAddress(order.getDeliveryAddress())
                .createdAt(order.getCreatedAt())
                .items(order.getItems().stream().map(item ->
                        OrderResponse.OrderItemResponse.builder()
                                .photoId(item.getPhoto().getId())
                                .printFormat(item.getPrintFormat())
                                .paperType(item.getPaperType())
                                .quantity(item.getQuantity())
                                .price(item.getPrice())
                                .build()
                ).collect(Collectors.toList()))
                .build();
    }
}