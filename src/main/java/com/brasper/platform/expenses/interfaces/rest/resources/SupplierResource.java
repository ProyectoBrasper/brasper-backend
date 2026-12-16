package com.brasper.platform.expenses.interfaces.rest.resources;

public record SupplierResource(Long id, String businessName, String ruc, String type, String phone,
        boolean active) {
}
