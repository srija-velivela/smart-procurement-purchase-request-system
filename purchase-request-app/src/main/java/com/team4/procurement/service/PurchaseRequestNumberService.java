package com.team4.procurement.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class PurchaseRequestNumberService {
    private final JdbcTemplate jdbcTemplate;

    public PurchaseRequestNumberService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Must be called inside the request-creation transaction. The row lock
    // serializes number allocation without relying on TiDB AUTO_INCREMENT.
    public long nextNumber() {
        Long next = jdbcTemplate.queryForObject(
            "SELECT next_value FROM procurement_sequences WHERE sequence_name = ? FOR UPDATE",
            Long.class, "PURCHASE_REQUEST"
        );
        if (next == null) {
            throw new IllegalStateException("Purchase request number sequence is not initialized");
        }
        jdbcTemplate.update(
            "UPDATE procurement_sequences SET next_value = ? WHERE sequence_name = ?",
            next + 1, "PURCHASE_REQUEST"
        );
        return next;
    }
}
