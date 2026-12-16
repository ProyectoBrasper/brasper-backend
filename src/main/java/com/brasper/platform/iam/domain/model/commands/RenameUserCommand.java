package com.brasper.platform.iam.domain.model.commands;

public record RenameUserCommand(Long userId, String fullName) {
}
