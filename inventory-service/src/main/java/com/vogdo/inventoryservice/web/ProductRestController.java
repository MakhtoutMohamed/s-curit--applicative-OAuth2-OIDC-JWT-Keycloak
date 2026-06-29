package com.vogdo.inventoryservice.web;

import java.util.List;

import com.vogdo.inventoryservice.model.Product;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductRestController {

    private final List<Product> products = List.of(
            new Product(1L, "Computer", 8500, 8),
            new Product(2L, "Printer", 1800, 15),
            new Product(3L, "Smartphone", 6200, 20)
    );

    @GetMapping
    public List<Product> products() {
        return products;
    }

    @GetMapping("/profile")
    public Authentication authentication(Authentication authentication) {
        return authentication;
    }

    @GetMapping("/admin/report")
    @PreAuthorize("hasRole('ADMIN')")
    public String adminReport() {
        return "Rapport admin inventory-service";
    }
}
