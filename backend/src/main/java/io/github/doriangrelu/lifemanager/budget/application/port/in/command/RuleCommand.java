package io.github.doriangrelu.lifemanager.budget.application.port.in.command;

import java.util.UUID;

/** Règle d'un commerçant ; {@code categoryId} est ignoré pour une suppression. */
public record RuleCommand(String requesterId, UUID householdId, String merchantKey, UUID categoryId) {
}
