package com.brasper.platform.staff.domain.model.commands;

import com.brasper.platform.shared.domain.model.valueobjects.Money;

/** A null full name keeps the current one (clients that only change position and salary leave it out). */
public record UpdateEmployeeCommand(Long employeeId, String position, Money monthlySalary, String fullName) {
    public UpdateEmployeeCommand(Long employeeId, String position, Money monthlySalary) {
        this(employeeId, position, monthlySalary, null);
    }
}
