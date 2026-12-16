package com.brasper.platform.expenses.interfaces.rest.resources;

import com.brasper.platform.expenses.domain.model.valueobjects.SupplierType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateSupplierResource(
        @NotBlank @Size(max = 200) String businessName,
        @Size(max = 30) String phone,
        /** Optional: absent or blank keeps the current RUC. */
        String ruc,
        /** Optional: absent keeps the current type. */
        SupplierType type) {
}
