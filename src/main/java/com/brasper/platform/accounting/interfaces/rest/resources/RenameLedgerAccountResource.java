package com.brasper.platform.accounting.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameLedgerAccountResource(@NotBlank @Size(max = 200) String name) { }
