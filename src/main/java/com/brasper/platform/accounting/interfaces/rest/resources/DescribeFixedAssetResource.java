package com.brasper.platform.accounting.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DescribeFixedAssetResource(@NotBlank @Size(max = 300) String description) { }
