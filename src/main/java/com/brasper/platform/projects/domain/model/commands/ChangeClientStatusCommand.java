package com.brasper.platform.projects.domain.model.commands;

/** Deactivates ({@code active = false}) or reactivates a client. */
public record ChangeClientStatusCommand(Long clientId, boolean active) {
}
