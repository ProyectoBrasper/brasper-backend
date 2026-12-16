package com.brasper.platform.accounting.domain.model.commands;

/** Only the description changes: amounts, dates and useful life are already in the books. */
public record DescribeFixedAssetCommand(Long fixedAssetId, String description) {
}
