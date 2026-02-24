package com.photosalon.api.controller;

import com.photosalon.api.model.Customer;
import com.photosalon.api.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CustomerController {
    private final CustomerService customerService;

    @PostMapping("/register")
    public ResponseEntity<Customer> register(@RequestBody RegisterRequest request) {
        Customer customer = customerService.register(
                request.getEmail(),
                request.getPassword(),
                request.getPhone(),
                request.getRole()
        );
        return ResponseEntity.status(201).body(customer);
    }

    @GetMapping("/{email}")
    public ResponseEntity<Customer> getByEmail(@PathVariable String email) {
        try {
            return ResponseEntity.ok(customerService.getByEmail(email));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // Внутренний класс запроса
    public static class RegisterRequest {
        private String email;
        private String password;
        private String phone;
        private String role;

        // Getters and Setters
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }

        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }
}