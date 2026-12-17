package com.brasper.platform.treasury.domain.model.commands;

/** Deactivates ({@code active = false}) or reactivates a partner. */
public record ChangePartnerStatusCommand(Long partnerId, boolean active) {
}
