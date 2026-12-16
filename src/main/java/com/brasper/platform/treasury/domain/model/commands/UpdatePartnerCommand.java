package com.brasper.platform.treasury.domain.model.commands;

public record UpdatePartnerCommand(Long partnerId, String fullName, String role) {
}
