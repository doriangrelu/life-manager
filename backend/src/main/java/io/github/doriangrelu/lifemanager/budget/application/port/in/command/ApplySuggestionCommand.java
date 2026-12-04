package io.github.doriangrelu.lifemanager.budget.application.port.in.command;

import java.util.UUID;

/** Suggestion acceptée : nom de la famille. */
public record ApplySuggestionCommand(String requesterId, UUID householdId, String family) {
}
