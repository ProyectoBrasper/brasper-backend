package com.brasper.platform.projects.domain.model.commands;

import com.brasper.platform.shared.domain.model.valueobjects.Ruc;

/**
 * A null RUC keeps the current one (clients that do not send it). A new RUC corrects a typo: invoices point to the
 * client by id, so they show the corrected RUC too. Another company is a new client, not a corrected RUC.
 */
public record UpdateClientCommand(Long clientId, String businessName, String contactName, String phone,
        String email, Ruc ruc) {
    public UpdateClientCommand(Long clientId, String businessName, String contactName, String phone, String email) {
        this(clientId, businessName, contactName, phone, email, null);
    }
}
