package com.photosalon.api.service;

import com.photosalon.api.model.Customer;
import com.photosalon.api.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private final CustomerRepository repository;

    public Customer register(String email, String password, String phone, String role) {
        String userRole = "ADMIN".equals(role) ? "ADMIN" : "USER";

        Customer customer = new Customer(email, password, phone, userRole);
        return repository.save(customer);
    }

    public Customer getByEmail(String email) {
        return repository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Customer not found"));
    }

    public Customer getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Customer not found"));
    }
}