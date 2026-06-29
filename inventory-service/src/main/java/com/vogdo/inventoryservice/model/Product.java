package com.vogdo.inventoryservice.model;

public record Product(Long id, String name, double price, int quantity) {
}
