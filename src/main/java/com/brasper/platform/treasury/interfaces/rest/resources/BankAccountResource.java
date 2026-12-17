package com.brasper.platform.treasury.interfaces.rest.resources;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BankAccountResource(Long id, String bank, String accountNumber, String type, String currency,
                                  BigDecimal openingBalance, LocalDate openedOn,
                                  BigDecimal currentBalance, boolean active) {
}
