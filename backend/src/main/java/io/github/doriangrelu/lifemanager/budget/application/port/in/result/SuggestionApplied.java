package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import java.util.UUID;

/** Suggestion acceptée : catégorie créée (ou réutilisée) et nombre de dépenses rangées dedans. */
public record SuggestionApplied(UUID categoryId, int classified) {
}
