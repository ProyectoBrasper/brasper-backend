package com.brasper.platform.iam.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameUserResource(@NotBlank @Size(max = 150) String fullName) {
}
