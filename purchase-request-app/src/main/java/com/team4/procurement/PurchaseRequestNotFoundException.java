package com.team4.procurement;

public class PurchaseRequestNotFoundException extends RuntimeException {

    public PurchaseRequestNotFoundException(String message) {
        super(message);
    }
}