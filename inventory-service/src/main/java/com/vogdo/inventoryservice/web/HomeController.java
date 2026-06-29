package com.vogdo.inventoryservice.web;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping("/")
    public Map<String, String> home() {
        return Map.of(
                "application", "inventory-service",
                "securedEndpoint", "/api/products",
                "message", "Use a Keycloak access token to call secured APIs"
        );
    }
}
